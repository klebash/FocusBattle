package com.focusbattle.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusbattle.app.data.FocusStorage
import com.focusbattle.app.data.MatchEngine
import com.focusbattle.app.data.SupabaseClient
import com.focusbattle.app.data.SupabaseConfig
import com.focusbattle.app.data.TeamRepository
import com.focusbattle.app.model.ActiveSessionInfo
import com.focusbattle.app.model.AppTab
import com.focusbattle.app.model.FocusBattleState
import com.focusbattle.app.model.GameMode
import com.focusbattle.app.model.Player
import com.focusbattle.app.model.PlayerProgress
import com.focusbattle.app.model.SessionRecord
import com.focusbattle.app.service.StrictOverlayService
import com.focusbattle.app.ui.components.NavMarketIcon
import com.focusbattle.app.ui.components.NavPitchIcon
import com.focusbattle.app.ui.components.NavStatsIcon
import com.focusbattle.app.ui.components.NavTimerIcon
import com.focusbattle.app.ui.components.NavTrophyIcon
import com.focusbattle.app.ui.components.PlayerAvatar
import com.focusbattle.app.ui.screens.FocusScreen
import com.focusbattle.app.ui.screens.LeagueScreen
import com.focusbattle.app.ui.screens.ModeSelectScreen
import com.focusbattle.app.ui.screens.SquadScreen
import com.focusbattle.app.ui.screens.StatsScreen
import com.focusbattle.app.ui.screens.TeamSelectScreen
import com.focusbattle.app.ui.theme.FocusBattleTheme
import com.focusbattle.app.ui.theme.StadiumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val storage = FocusStorage(applicationContext)

        setContent {
            FocusBattleApp(storage = storage)
        }
    }
}

private data class SessionResultPopup(
    val completed: Boolean,
    val player: Player,
    val minutes: Int,
    val coinsEarned: Int,
    val totalCoins: Int
)

@Composable
private fun FocusBattleApp(storage: FocusStorage) {
    var appState by remember { mutableStateOf(storage.load()) }
    var showTeamPicker by remember { mutableStateOf(!appState.hasCreatedClub) }
    var gameMode by remember { mutableStateOf<GameMode?>(null) } // Always ask Single vs Multi on launch!
    var activeTab by remember { mutableStateOf(AppTab.FOCUS) }

    val activeTeam = remember(appState.customClubName, appState.customClubColorHex) {
        TeamRepository.buildCustomClub(
            name = appState.customClubName ?: "My Club",
            primaryColorHex = appState.customClubColorHex
        )
    }
    val activeLeague = appState.leagues.firstOrNull { it.id == appState.activeLeagueId }

    var targetPlayer by remember {
        mutableStateOf(
            activeTeam.players.firstOrNull { !appState.unlockedPlayers.containsKey(it.id) }
                ?: activeTeam.players.first()
        )
    }
    var selectedMinutes by remember { mutableIntStateOf(25) }

    var isRunning by remember { mutableStateOf(false) }
    var totalSeconds by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var endAtMillis by remember { mutableStateOf(0L) }
    var leftAppWarning by remember { mutableStateOf(false) }
    var forceGiveUpLock by remember { mutableStateOf(false) }
    var resultPopup by remember { mutableStateOf<SessionResultPopup?>(null) }
    var hasOverlayPermission by remember { mutableStateOf(false) }
    var forceClosedNotice by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val supabase = remember { SupabaseClient(context) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncMessage by remember { mutableStateOf<String?>(null) }

    fun refreshOverlayPermission() {
        hasOverlayPermission = Settings.canDrawOverlays(context)
    }

    fun updateState(newState: FocusBattleState) {
        appState = newState
        storage.save(newState)
    }

    fun syncOnlineLeagues(silent: Boolean = true) {
        if (!SupabaseConfig.isConfigured) {
            if (!silent) {
                syncMessage = "Configure SUPABASE_URL & SUPABASE_ANON_KEY in SupabaseConfig.kt"
            }
            return
        }
        scope.launch {
            if (!silent) isSyncing = true
            val authRes = supabase.ensureSignedIn(activeTeam.name, appState.coins)
            if (authRes.isSuccess) {
                val remoteCoins = supabase.fetchProfileCoins().getOrNull()
                val syncedCoins = maxOf(appState.coins, remoteCoins ?: 0)
                if (syncedCoins != remoteCoins) {
                    supabase.syncProfileCoins(syncedCoins)
                }

                val leaguesRes = supabase.fetchMyLeagues()
                leaguesRes.onSuccess { remoteLeagues ->
                    // Only update Compose state when data actually changed (zero flicker / zero jitter!)
                    if (remoteLeagues != appState.leagues || syncedCoins != appState.coins) {
                        updateState(appState.copy(leagues = remoteLeagues, coins = syncedCoins))
                    }
                    if (!silent) syncMessage = null
                }.onFailure { err ->
                    if (!silent) syncMessage = "Sync error: ${err.message}"
                }
            } else if (!silent) {
                syncMessage = "Connection error: ${authRes.exceptionOrNull()?.message}"
            }
            if (!silent) isSyncing = false
        }
    }

    // Check overlay permission + handle force-closed session on fresh app launch
    LaunchedEffect(Unit) {
        refreshOverlayPermission()
        val dangling = appState.activeSession
        if (dangling != null && dangling.strictMode) {
            val record = SessionRecord(
                id = UUID.randomUUID().toString(),
                teamId = activeTeam.id,
                playerId = dangling.playerId,
                playerName = dangling.playerName,
                durationMinutes = dangling.durationMinutes,
                completed = false,
                timestampMillis = System.currentTimeMillis(),
                coinsEarned = 0
            )
            updateState(
                appState.copy(
                    activeSession = null,
                    history = appState.history + record,
                    currentStreak = 0
                )
            )
            forceClosedNotice = dangling.playerName
        } else if (dangling != null) {
            updateState(appState.copy(activeSession = null))
        }
        if (SupabaseConfig.isConfigured) {
            syncOnlineLeagues(silent = true)
        }
    }

    fun buyPlayer(player: Player) {
        if (appState.unlockedPlayers.containsKey(player.id)) return
        if (appState.coins < player.price) return

        val updatedPlayers = appState.unlockedPlayers.toMutableMap()
        updatedPlayers[player.id] = PlayerProgress(
            playerId = player.id,
            unlockedAtMillis = System.currentTimeMillis(),
            sessionsCompleted = 1,
            totalMinutes = 0
        )
        updateState(
            appState.copy(
                coins = appState.coins - player.price,
                unlockedPlayers = updatedPlayers
            )
        )
    }

    fun finishSession(completed: Boolean) {
        val duration = (totalSeconds / 60).coerceAtLeast(1)
        val coinsEarned = if (completed) duration * 2 else 0
        val newTotalCoins = appState.coins + coinsEarned

        // Completing a session awards Points (coins); owned players also gain training stars!
        val updatedPlayers = appState.unlockedPlayers.toMutableMap()
        val existing = updatedPlayers[targetPlayer.id]
        if (completed && existing != null) {
            updatedPlayers[targetPlayer.id] = existing.copy(
                sessionsCompleted = existing.sessionsCompleted + 1,
                totalMinutes = existing.totalMinutes + duration
            )
        }

        val record = SessionRecord(
            id = UUID.randomUUID().toString(),
            teamId = activeTeam.id,
            playerId = targetPlayer.id,
            playerName = targetPlayer.name,
            durationMinutes = duration,
            completed = completed,
            timestampMillis = System.currentTimeMillis(),
            coinsEarned = coinsEarned
        )

        val newStreak = if (completed) appState.currentStreak + 1 else 0
        val newBest = maxOf(appState.bestStreak, newStreak)

        // Also credit the active league's separate budget & focus minutes!
        val updatedLeagues = if (completed && appState.activeLeagueId != null) {
            appState.leagues.map { league ->
                if (league.id == appState.activeLeagueId) {
                    league.copy(
                        members = league.members.map { m ->
                            if (m.isUser) {
                                m.copy(
                                    budget = m.budget + coinsEarned,
                                    matchdayFocusMinutes = m.matchdayFocusMinutes + duration,
                                    totalFocusMinutes = m.totalFocusMinutes + duration
                                )
                            } else m
                        }
                    )
                } else league
            }
        } else {
            appState.leagues
        }

        StrictOverlayService.hide(context)
        updateState(
            appState.copy(
                unlockedPlayers = updatedPlayers,
                history = appState.history + record,
                coins = newTotalCoins,
                currentStreak = newStreak,
                bestStreak = newBest,
                leagues = updatedLeagues,
                activeSession = null
            )
        )

        // Push focus minutes & shared coins to Supabase when online
        if (completed && SupabaseConfig.isConfigured) {
            val activeL = updatedLeagues.firstOrNull { it.id == appState.activeLeagueId }
            val userM = activeL?.members?.firstOrNull { it.isUser }
            scope.launch {
                val authRes = supabase.ensureSignedIn(activeTeam.name, newTotalCoins)
                if (authRes.isSuccess) {
                    if (activeL != null && userM != null) {
                        supabase.syncFocusToLeague(
                            leagueId = activeL.id,
                            newMatchdayMinutes = userM.matchdayFocusMinutes,
                            newTotalMinutes = userM.totalFocusMinutes,
                            newCoins = newTotalCoins
                        )
                    } else {
                        supabase.syncProfileCoins(newTotalCoins)
                    }
                }
            }
        }

        isRunning = false
        endAtMillis = 0L
        leftAppWarning = false
        forceGiveUpLock = false
        resultPopup = SessionResultPopup(
            completed = completed,
            player = targetPlayer,
            minutes = duration,
            coinsEarned = coinsEarned,
            totalCoins = newTotalCoins
        )
    }

    // Wall-clock accurate countdown (continues seamlessly while screen is locked/off!)
    LaunchedEffect(isRunning, endAtMillis, forceGiveUpLock) {
        if (isRunning && !forceGiveUpLock && endAtMillis > 0L) {
            while (isRunning && !forceGiveUpLock) {
                val leftSec = ((endAtMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                remainingSeconds = leftSec
                if (leftSec <= 0) {
                    finishSession(completed = true)
                    break
                }
                delay(1000L)
            }
        }
    }

    // Silent automatic background sync: every 25s while viewing League/Club tabs (zero visual shift)
    LaunchedEffect(activeTab) {
        if (SupabaseConfig.isConfigured && (activeTab == AppTab.LEAGUE || activeTab == AppTab.LEAGUE_CLUB)) {
            while (true) {
                syncOnlineLeagues(silent = true)
                delay(25_000L)
            }
        }
    }

    // Auto-kickoff any due 22:00 matchdays (without re-triggering network sync loop)
    LaunchedEffect(appState.leagues) {
        val now = System.currentTimeMillis()
        appState.leagues.forEach { league ->
            val due = league.matches.isNotEmpty() &&
                league.currentMatchday <= league.totalMatchdays &&
                league.nextMatchdayAtMillis > 0L &&
                now >= league.nextMatchdayAtMillis
            if (due) {
                val playedMd = league.currentMatchday
                val (updated, _) = MatchEngine.playCurrentMatchday(league, activeTeam.players)
                updateState(
                    appState.copy(
                        leagues = appState.leagues.map { if (it.id == updated.id) updated else it }
                    )
                )
                if (SupabaseConfig.isConfigured) {
                    scope.launch { supabase.saveMatchdayResults(updated, playedMd) }
                }
            }
        }
    }

    // Intercept system Back button while Focus is running in Strict Mode
    BackHandler(enabled = isRunning && appState.strictMode && !forceGiveUpLock) {
        forceGiveUpLock = true
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isRunning, appState.strictMode) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    refreshOverlayPermission()
                    StrictOverlayService.hide(context)
                    if (isRunning && !forceGiveUpLock && endAtMillis > 0L) {
                        val leftSec = ((endAtMillis - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                        remainingSeconds = leftSec
                        if (leftSec <= 0) {
                            finishSession(completed = true)
                        }
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isRunning && appState.strictMode) {
                        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        val screenOn = pm.isInteractive
                        val inPhoneCall = am.mode == AudioManager.MODE_RINGTONE ||
                            am.mode == AudioManager.MODE_IN_CALL ||
                            am.mode == AudioManager.MODE_IN_COMMUNICATION

                        // Only penalize when screen is ON and user is NOT on a phone call!
                        if (screenOn && !inPhoneCall) {
                            leftAppWarning = true
                            forceGiveUpLock = true
                            StrictOverlayService.show(
                                context = context,
                                clubColor = activeTeam.primaryColorHex.toInt()
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun buyLeaguePlayer(leagueId: String, player: Player) {
        if (appState.coins < player.price) return
        var bought = false
        val updatedLeagues = appState.leagues.map { league ->
            if (league.id == leagueId) {
                league.copy(
                    members = league.members.map { m ->
                        if (m.isUser && player.id !in m.unlockedPlayerIds) {
                            bought = true
                            m.copy(unlockedPlayerIds = m.unlockedPlayerIds + player.id)
                        } else m
                    }
                )
            } else league
        }
        if (bought) {
            val newCoins = appState.coins - player.price
            updateState(
                appState.copy(
                    coins = newCoins,
                    leagues = updatedLeagues
                )
            )
            if (SupabaseConfig.isConfigured) {
                val ownedIds = updatedLeagues
                    .firstOrNull { it.id == leagueId }
                    ?.members?.firstOrNull { it.isUser }?.unlockedPlayerIds ?: emptyList()
                scope.launch {
                    supabase.syncLeagueSquadPurchase(leagueId, ownedIds, newCoins)
                }
            }
        }
    }

    FocusBattleTheme(team = activeTeam) {
        if (showTeamPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StadiumColors.NightBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                TeamSelectScreen(
                    appState = appState,
                    onClubSaved = { name, colorHex ->
                        updateState(
                            appState.copy(
                                selectedTeamId = "custom_club",
                                customClubName = name,
                                customClubColorHex = colorHex
                            )
                        )
                        showTeamPicker = false
                    }
                )
            }
        } else if (gameMode == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StadiumColors.NightBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                ModeSelectScreen(
                    singleTeam = activeTeam,
                    appState = appState,
                    onSelectSingle = {
                        gameMode = GameMode.SINGLE_PLAYER
                        activeTab = AppTab.FOCUS
                    },
                    onSelectMulti = {
                        gameMode = GameMode.MULTIPLAYER
                        activeTab = AppTab.LEAGUE
                    }
                )
            }
        } else {
            val tabsForMode = if (gameMode == GameMode.SINGLE_PLAYER) {
                listOf(AppTab.FOCUS, AppTab.SQUAD, AppTab.MARKET, AppTab.STATS)
            } else {
                listOf(AppTab.FOCUS, AppTab.LEAGUE, AppTab.LEAGUE_CLUB, AppTab.STATS)
            }

            Scaffold(
                containerColor = StadiumColors.NightBg,
                bottomBar = {
                    BottomNavBar(
                        tabs = tabsForMode,
                        activeTab = activeTab,
                        primaryColor = StadiumColors.AppBlue,
                        onTabSelected = { activeTab = it }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Persistent top banner across ALL tabs while a focus session is active
                    if (isRunning && activeTab != AppTab.FOCUS) {
                        val bMins = remainingSeconds / 60
                        val bSecs = remainingSeconds % 60
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(StadiumColors.AppBlue)
                                .clickable { activeTab = AppTab.FOCUS }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Focus • %02d:%02d".format(bMins, bSecs),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Return →",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        AppTab.FOCUS -> FocusScreen(
                            team = activeTeam,
                            appState = appState,
                            selectedMinutes = selectedMinutes,
                            onMinutesChange = { selectedMinutes = it },
                            targetPlayer = targetPlayer,
                            isRunning = isRunning,
                            remainingSeconds = remainingSeconds,
                            totalSeconds = totalSeconds,
                            leftAppWarning = leftAppWarning,
                            onStart = {
                                val durationSec = selectedMinutes * 60
                                val endAt = System.currentTimeMillis() + durationSec * 1000L
                                totalSeconds = durationSec
                                remainingSeconds = durationSec
                                endAtMillis = endAt
                                leftAppWarning = false
                                forceGiveUpLock = false
                                isRunning = true
                                updateState(
                                    appState.copy(
                                        activeSession = ActiveSessionInfo(
                                            playerId = targetPlayer.id,
                                            playerName = targetPlayer.name,
                                            durationMinutes = selectedMinutes,
                                            endAtMillis = endAt,
                                            strictMode = appState.strictMode
                                        )
                                    )
                                )
                            },
                            onGiveUpConfirm = { finishSession(completed = false) },
                            onToggleStrictMode = { enabled ->
                                updateState(appState.copy(strictMode = enabled))
                            },
                            onDismissWarning = { leftAppWarning = false },
                            onChangeTeam = { gameMode = null },
                            onOpenMarket = {
                                activeTab = if (gameMode == GameMode.SINGLE_PLAYER) AppTab.MARKET else AppTab.LEAGUE_CLUB
                            },
                            hasOverlayPermission = hasOverlayPermission,
                            onRequestOverlayPermission = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        )

                        AppTab.SQUAD -> SquadScreen(
                            team = activeTeam,
                            appState = appState,
                            initialMarketOpen = false,
                            lockedViewMode = true,
                            onBuyPlayer = { player -> buyPlayer(player) },
                            onSetFocusTarget = { player ->
                                targetPlayer = player
                                activeTab = AppTab.FOCUS
                            },
                            onChangeTeam = { showTeamPicker = true }
                        )

                        AppTab.MARKET -> SquadScreen(
                            team = activeTeam,
                            appState = appState,
                            initialMarketOpen = true,
                            lockedViewMode = true,
                            onBuyPlayer = { player -> buyPlayer(player) },
                            onSetFocusTarget = { player ->
                                targetPlayer = player
                                activeTab = AppTab.FOCUS
                            },
                            onChangeTeam = { showTeamPicker = true }
                        )

                        AppTab.LEAGUE_CLUB -> {
                            val league = activeLeague
                            if (league == null) {
                                LeagueScreen(
                                    team = activeTeam,
                                    appState = appState,
                                    onCreateLeague = { name, cadence, botCount, startingBudget, code, clubName, clubColorHex ->
                                        val created = MatchEngine.createLeague(
                                            name = name,
                                            cadence = cadence,
                                            userClubName = clubName,
                                            userClubColorHex = clubColorHex,
                                            botCount = botCount,
                                            startingBudget = startingBudget,
                                            allPlayers = activeTeam.players,
                                            customCode = code
                                        )
                                        updateState(
                                            appState.copy(
                                                leagues = appState.leagues + created,
                                                activeLeagueId = created.id
                                            )
                                        )
                                    },
                                    onSelectLeague = { id ->
                                        updateState(appState.copy(activeLeagueId = id))
                                    },
                                    onGenerateSchedule = { l ->
                                        val schedule = MatchEngine.generateRoundRobinPublic(l.members)
                                        val totalMd = schedule.maxOfOrNull { it.matchday } ?: 1
                                        val updated = l.copy(matches = schedule, totalMatchdays = totalMd, currentMatchday = 1)
                                        updateState(appState.copy(leagues = appState.leagues.map { if (it.id == updated.id) updated else it }))
                                        if (SupabaseConfig.isConfigured) {
                                            scope.launch { supabase.saveOnlineSchedule(l.id, schedule, totalMd) }
                                        }
                                    },
                                    onPlayMatchday = { l ->
                                        val playedMd = l.currentMatchday
                                        val (updated, userMatch) = MatchEngine.playCurrentMatchday(l, activeTeam.players)
                                        updateState(
                                            appState.copy(
                                                leagues = appState.leagues.map { if (it.id == updated.id) updated else it }
                                            )
                                        )
                                        if (SupabaseConfig.isConfigured) {
                                            scope.launch { supabase.saveMatchdayResults(updated, playedMd) }
                                        }
                                        userMatch
                                    },
                                    onBuyLeaguePlayer = { leagueId, player ->
                                        buyLeaguePlayer(leagueId, player)
                                    }
                                )
                            } else {
                                val userMember = league.members.firstOrNull { it.isUser }
                                val leagueTeam = TeamRepository.buildCustomClub(
                                    name = userMember?.name ?: league.userClubName,
                                    primaryColorHex = league.userClubColorHex
                                )
                                val leagueProgressMap = (userMember?.unlockedPlayerIds ?: emptyList()).associateWith { id ->
                                    PlayerProgress(playerId = id, unlockedAtMillis = 0L, sessionsCompleted = 1)
                                }
                                SquadScreen(
                                    team = leagueTeam,
                                    appState = appState.copy(unlockedPlayers = leagueProgressMap),
                                    initialMarketOpen = false,
                                    lockedViewMode = false,
                                    onBuyPlayer = { player -> buyLeaguePlayer(league.id, player) },
                                    onSetFocusTarget = { player ->
                                        targetPlayer = player
                                        activeTab = AppTab.FOCUS
                                    },
                                    onChangeTeam = { gameMode = null }
                                )
                            }
                        }

                        AppTab.LEAGUE -> LeagueScreen(
                            team = activeTeam,
                            appState = appState,
                            isSyncing = isSyncing,
                            syncMessage = syncMessage,
                            onSyncOnline = { syncOnlineLeagues(silent = false) },
                            onCreateLeague = { name, cadence, botCount, startingBudget, code, clubName, clubColorHex ->
                                if (SupabaseConfig.isConfigured) {
                                    scope.launch {
                                        isSyncing = true
                                        val authRes = supabase.ensureSignedIn(clubName, appState.coins)
                                        if (authRes.isSuccess) {
                                            val starters = activeTeam.players.take(2).map { it.id }
                                            val res = if (!code.isNullOrBlank()) {
                                                supabase.joinLeagueByCode(
                                                    inviteCode = code,
                                                    clubName = clubName,
                                                    clubColorHex = clubColorHex,
                                                    starterPlayerIds = starters
                                                )
                                            } else {
                                                supabase.createOnlineLeague(
                                                    name = name,
                                                    cadence = cadence,
                                                    clubName = clubName,
                                                    clubColorHex = clubColorHex,
                                                    startingBudget = startingBudget,
                                                    starterPlayerIds = starters
                                                )
                                            }
                                            res.onSuccess { league ->
                                                val merged = appState.leagues.filter { it.id != league.id } + league
                                                updateState(appState.copy(leagues = merged, activeLeagueId = league.id))
                                                syncMessage = "League ready! Code: ${league.inviteCode}"
                                            }.onFailure { err ->
                                                syncMessage = "Error: ${err.message}"
                                            }
                                        } else {
                                            syncMessage = "Connection error: ${authRes.exceptionOrNull()?.message}"
                                        }
                                        isSyncing = false
                                    }
                                } else {
                                    val league = MatchEngine.createLeague(
                                        name = name,
                                        cadence = cadence,
                                        userClubName = clubName,
                                        userClubColorHex = clubColorHex,
                                        botCount = botCount,
                                        startingBudget = startingBudget,
                                        allPlayers = activeTeam.players,
                                        customCode = code
                                    )
                                    updateState(
                                        appState.copy(
                                            leagues = appState.leagues + league,
                                            activeLeagueId = league.id
                                        )
                                    )
                                }
                            },
                            onSelectLeague = { id ->
                                updateState(appState.copy(activeLeagueId = id))
                            },
                            onGenerateSchedule = { league ->
                                val schedule = MatchEngine.generateRoundRobinPublic(league.members)
                                val totalMd = schedule.maxOfOrNull { it.matchday } ?: 1
                                val nextKickoff = MatchEngine.computeNextKickoffMillis(league.cadence)
                                val updated = league.copy(
                                    matches = schedule,
                                    totalMatchdays = totalMd,
                                    currentMatchday = 1,
                                    nextMatchdayAtMillis = nextKickoff
                                )
                                updateState(appState.copy(leagues = appState.leagues.map { if (it.id == updated.id) updated else it }))
                                if (SupabaseConfig.isConfigured) {
                                    scope.launch {
                                        isSyncing = true
                                        supabase.saveOnlineSchedule(league.id, schedule, totalMd)
                                            .onSuccess { syncMessage = "Schedule created!" }
                                            .onFailure { syncMessage = "Schedule error: ${it.message}" }
                                        isSyncing = false
                                    }
                                }
                            },
                            onPlayMatchday = { league ->
                                val playedMd = league.currentMatchday
                                val (updated, userMatch) = MatchEngine.playCurrentMatchday(league, activeTeam.players)
                                updateState(
                                    appState.copy(
                                        leagues = appState.leagues.map { if (it.id == updated.id) updated else it }
                                    )
                                )
                                if (SupabaseConfig.isConfigured) {
                                    scope.launch {
                                        isSyncing = true
                                        supabase.saveMatchdayResults(updated, playedMd)
                                            .onSuccess { syncMessage = "MD $playedMd saved!" }
                                            .onFailure { syncMessage = "Matchday error: ${it.message}" }
                                        isSyncing = false
                                    }
                                }
                                userMatch
                            },
                            onBuyLeaguePlayer = { leagueId, player ->
                                buyLeaguePlayer(leagueId, player)
                            }
                        )

                        AppTab.STATS -> StatsScreen(
                            team = activeTeam,
                            appState = appState
                        )
                    }
                    }
                }
            }
        }

        // Notice if a previous session was force-closed
        forceClosedNotice?.let {
            val primary = Color(activeTeam.primaryColorHex)
            AlertDialog(
                onDismissRequest = { forceClosedNotice = null },
                containerColor = StadiumColors.CardBg,
                title = {
                    Text(
                        text = "Red Card!",
                        color = StadiumColors.RedCard,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Text(
                        text = "Your previous focus session was closed abruptly and recorded as a Red Card.",
                        color = StadiumColors.TextSecondary,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { forceClosedNotice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // Un-dismissable blocking banner/modal when user leaves the app or presses Back in Strict Mode
        if (forceGiveUpLock && isRunning) {
            val primary = StadiumColors.AppBlue
            Dialog(
                onDismissRequest = { /* Blocked: user must give up explicitly */ },
                properties = DialogProperties(
                    dismissOnBackPress = false,
                    dismissOnClickOutside = false,
                    usePlatformDefaultWidth = false
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(primary.copy(alpha = 0.96f))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 64.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .border(2.dp, Color(0x55000000), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "!",
                                color = primary,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "You left the app!",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Strict Mode is active.\nYou must give up this session.",
                            color = Color(0xEEFFFFFF),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { finishSession(completed = false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = primary
                            )
                        ) {
                            Text(
                                text = "Give Up (Red Card)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        resultPopup?.let { popup ->
            val primary = StadiumColors.AppBlue
            val clubColor = Color(activeTeam.primaryColorHex)
            AlertDialog(
                onDismissRequest = { resultPopup = null },
                containerColor = StadiumColors.CardBg,
                title = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (popup.completed) {
                            PlayerAvatar(
                                playerId = popup.player.id,
                                playerName = popup.player.name,
                                number = popup.player.number,
                                kitColor = if (popup.player.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                                accentColor = clubColor,
                                unlocked = true,
                                showLockOverlay = false,
                                size = 90.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "+${popup.coinsEarned} ★ Earned!",
                                color = primary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            PlayerAvatar(
                                playerId = popup.player.id,
                                playerName = popup.player.name,
                                number = popup.player.number,
                                kitColor = if (popup.player.position.code == "GK") Color(0xFF1B5E20) else clubColor,
                                accentColor = StadiumColors.RedCard,
                                unlocked = true,
                                redCarded = true,
                                showLockOverlay = false,
                                size = 90.dp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Red Card!",
                                color = StadiumColors.RedCard,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                },
                text = {
                    Text(
                        text = if (popup.completed) {
                            "Completed ${popup.minutes} min of focus!\nBalance: ${popup.totalCoins} ★"
                        } else {
                            "Session abandoned — 0 points earned."
                        },
                        color = StadiumColors.TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            resultPopup = null
                            if (popup.completed) {
                                activeTab = if (gameMode == GameMode.SINGLE_PLAYER) AppTab.MARKET else AppTab.LEAGUE_CLUB
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primary)
                    ) {
                        Text(
                            text = if (popup.completed) "Open Market" else "OK",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun BottomNavBar(
    tabs: List<AppTab>,
    activeTab: AppTab,
    primaryColor: Color,
    onTabSelected: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(width = 1.dp, color = StadiumColors.CardBorder)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { tab ->
            val selected = tab == activeTab
            val iconColor = if (selected) Color.White else primaryColor

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) primaryColor else Color.Transparent)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (tab) {
                    AppTab.FOCUS -> NavTimerIcon(color = iconColor)
                    AppTab.SQUAD, AppTab.LEAGUE_CLUB -> NavPitchIcon(color = iconColor)
                    AppTab.MARKET -> NavMarketIcon(color = iconColor)
                    AppTab.LEAGUE -> NavTrophyIcon(color = iconColor)
                    AppTab.STATS -> NavStatsIcon(color = iconColor)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tab.labelGr,
                    color = if (selected) Color.White else StadiumColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
