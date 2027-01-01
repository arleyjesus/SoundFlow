package com.example.comarleyaetheraudio

import android.os.Bundle
import com.example.comarleyaetheraudio.ui.theme.appBackdropModifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.comarleyaetheraudio.ui.theme.SoundFlowIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.comarleyaetheraudio.data.local.MusicDatabase
import com.example.comarleyaetheraudio.data.local.util.CoverCacheManager
import com.example.comarleyaetheraudio.data.local.util.FolderScanner
import com.example.comarleyaetheraudio.data.player.AudioPlayerHandler
import com.example.comarleyaetheraudio.data.repository.AudioRepositoryImpl
import com.example.comarleyaetheraudio.data.repository.SettingsRepository
import com.example.comarleyaetheraudio.presentation.components.common.LocalNowPlaying
import com.example.comarleyaetheraudio.presentation.components.common.NowPlayingInfo
import com.example.comarleyaetheraudio.presentation.navigation.SoundFlowBottomBar
import com.example.comarleyaetheraudio.presentation.player.MiniPlayer
import com.example.comarleyaetheraudio.domain.model.Song
import com.example.comarleyaetheraudio.presentation.library.LibraryViewModel
import com.example.comarleyaetheraudio.presentation.navigation.AppNavigation
import com.example.comarleyaetheraudio.presentation.navigation.Screen
import com.example.comarleyaetheraudio.presentation.player.FullPlayerSheet
import com.example.comarleyaetheraudio.presentation.player.MiniPlayerCard
import com.example.comarleyaetheraudio.presentation.player.PlaybackStatusBanner
import com.example.comarleyaetheraudio.ui.theme.ComarleyjesusaetheraudioTheme
import com.example.comarleyaetheraudio.ui.theme.LocalAppearance
import com.example.comarleyaetheraudio.ui.theme.platformAppearance
import com.example.comarleyaetheraudio.presentation.settings.LocalNetworkSettings
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LibraryViewModel

    override fun onStart() {
        super.onStart()
        if (::viewModel.isInitialized) viewModel.playerHandler.setUiForeground(true)
    }

    override fun onStop() {
        if (::viewModel.isInitialized) viewModel.playerHandler.setUiForeground(false)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LibraryViewModel::class.java))
                val database = MusicDatabase.getDatabase(applicationContext)
                val repository = AudioRepositoryImpl(applicationContext, database.musicDao(),
                    database.playlistDao(), FolderScanner(applicationContext))
                @Suppress("UNCHECKED_CAST")
                return LibraryViewModel(repository, AudioPlayerHandler(applicationContext),
                    SettingsRepository(applicationContext)) as T
            }
        })[LibraryViewModel::class.java]

        setContent {
            val appearance by viewModel.appearance.collectAsStateWithLifecycle()
            val network by viewModel.networkSettings.collectAsStateWithLifecycle()
            // Wait for the first persisted snapshot instead of flashing the default palette.
            appearance?.takeIf { network != null }?.let { preferences ->
                val settings = platformAppearance(preferences)
                SideEffect {
                    val bars = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT) { settings.isDarkMode }
                    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                }
                CompositionLocalProvider(LocalAppearance provides settings, LocalNetworkSettings provides requireNotNull(network)) {
                    ComarleyjesusaetheraudioTheme(settings.isDarkMode, settings.theme) {
                        MainAppStructure(viewModel = viewModel, isDarkMode = settings.isDarkMode)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainAppStructure(viewModel: LibraryViewModel, isDarkMode: Boolean) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val artistGrouped by viewModel.artistGrouped.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val navigationState = viewModel.navigationPlayerState.collectAsStateWithLifecycle()
    val currentTheme = LocalAppearance.current.theme

    var showFullPlayer by rememberSaveable { mutableStateOf(false) }
    // Keep the covered destination mounted without invalidating its rows on each skip.
    // The collector stays hot, so dismissal immediately reads the latest track.
    // Freeze the equalizer as well. A snapshot with isPlaying=true keeps
    // invalidating the window behind the opaque player on every vsync.
    val playerState = if (showFullPlayer) remember {
        viewModel.navigationPlayerState.value.copy(isPlaying = false)
    } else navigationState.value
    val navContainerColor = if (LocalAppearance.current.glass)
        MaterialTheme.colorScheme.surface.copy(alpha = .90f) else MaterialTheme.colorScheme.background

    Scaffold(
        modifier = Modifier.appBackdropModifier(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (!WindowInsets.isImeVisible) {
                val tabs: @Composable () -> Unit = {
                    SoundFlowBottomBar(currentRoute) { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
                val bar = Modifier.fillMaxWidth().background(navContainerColor)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
                if (com.example.comarleyaetheraudio.presentation.components.wideWindow() && !showFullPlayer && playerState.currentSong != null) {
                    Row(bar.navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { MiniPlayerHost(viewModel) { showFullPlayer = true } }
                        Box(Modifier.weight(1.1f)) { tabs() }
                    }
                } else {
                    Column(bar) {
                        if (!showFullPlayer) MiniPlayerHost(viewModel) { showFullPlayer = true }
                        tabs()
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).consumeWindowInsets(paddingValues).imePadding()) {
            CompositionLocalProvider(LocalNowPlaying provides NowPlayingInfo(playerState.currentSong?.id, playerState.isPlaying)) {
            AppNavigation(
                navController = navController,
                viewModel = viewModel,
                songs = songs,
                artistGrouped = artistGrouped,
                playlists = playlists,
                favoriteIds = favoriteIds,
                folders = folders,
                playerState = playerState,
                currentTheme = currentTheme,
                isDarkMode = isDarkMode
            )
            }

            if (showFullPlayer) {
                FullPlayerHost(viewModel, isDarkMode, { showFullPlayer = false; navController.navigate(Screen.AudioFx.route) { launchSingleTop = true } }) { showFullPlayer = false }
            }

            com.example.comarleyaetheraudio.presentation.updates.VersionNoticesHost(viewModel.versionNotices, LocalNetworkSettings.current.updates)
        }
    }
}

@Composable
private fun MiniPlayerHost(viewModel: LibraryViewModel, onExpand: () -> Unit) {
    val holder = viewModel.playerState.collectAsStateWithLifecycle()
    val state = holder.value
    val song = state.currentSong
    PlaybackStatusBanner(state, viewModel.playerHandler::retryPlayback)
    if (song != null) MiniPlayer(song, state.isPlaying, progress = {
        val latest = holder.value
        if (latest.duration > 0) (latest.currentPosition.toFloat() / latest.duration).coerceIn(0f, 1f) else 0f
    }, onTogglePlayPause = viewModel::onTogglePlayPause,
        onNext = viewModel.playerHandler::playNext, onPrevious = viewModel.playerHandler::playPrevious, onOpen = onExpand)

}

@Composable
private fun FullPlayerHost(viewModel: LibraryViewModel, isDarkMode: Boolean, onFx: () -> Unit, onDismiss: () -> Unit) {
    val state by viewModel.playerState.collectAsStateWithLifecycle()
    val timer by viewModel.playerHandler.sleepTimerState.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val song = state.currentSong
    val queue by viewModel.playerHandler.queue.collectAsStateWithLifecycle()
    val library by viewModel.songs.collectAsStateWithLifecycle()
    FullPlayerSheet(library = library, onOpenFx = onFx, onEditQueue = viewModel.playerHandler::editQueue,
        onSaveSession = viewModel.playerHandler::saveSession, isDarkMode = isDarkMode, playerState = state,
        queue = queue, onPlayFromQueue = { viewModel.playerHandler.playSong(it, queue, state.isShuffleEnabled) },
        currentTimerMinutes = timer.remainingMinutes, sleepTimerState = timer,
        onStartTimer = viewModel.playerHandler::startSleepTimer,
        onCancelTimer = viewModel.playerHandler::cancelSleepTimer,
        isFavorite = song?.id in favorites, onToggleFavorite = { song?.let { viewModel.toggleFavorite(it.id) } },
        onDismiss = onDismiss, onTogglePlayPause = viewModel::onTogglePlayPause,
        onSeekTo = viewModel.playerHandler::seekTo, onNext = viewModel.playerHandler::playNext,
        onPrevious = viewModel.playerHandler::playPrevious, onRewind = { viewModel.playerHandler.seekRewind() },
        onForward = { viewModel.playerHandler.seekForward() }, onToggleShuffle = viewModel.playerHandler::toggleShuffle,
        onRetry = viewModel.playerHandler::retryPlayback,
        onCycleRepeat = viewModel.playerHandler::cycleRepeatMode,
        inspectAudio = viewModel::inspectAudio,
        onEditTags = { title, artist, album -> song?.let { viewModel.updateSongTags(it, title, artist, album) } })
}

@Composable
private fun MiniPlayerSongCover(song: Song) {
    val context = LocalContext.current
    var cachedCoverFile by remember(song.id) { mutableStateOf<File?>(null) }

    LaunchedEffect(song.id) {
        cachedCoverFile = CoverCacheManager.getOrFetchCover(
            context = context,
            songId = song.id,
            uri = song.albumArtUri,
            path = song.path
        )
    }

    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (cachedCoverFile != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(cachedCoverFile)
                    .crossfade(LocalAppearance.current.motionEnabled)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (song.albumArtUri != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(song.albumArtUri)
                    .crossfade(LocalAppearance.current.motionEnabled)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}
