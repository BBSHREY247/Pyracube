package com.pyracube.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import com.pyracube.music.data.DownloadRepository
import com.pyracube.music.data.DownloadQueueController
import com.pyracube.music.data.MusicRepository
import com.pyracube.music.data.MusicStorageManager
import com.pyracube.music.data.PlaybackPreferences
import com.pyracube.music.player.PlayerManager
import com.pyracube.music.permissions.musicPermission
import com.pyracube.music.ui.components.BottomNavigationBar
import com.pyracube.music.ui.components.MiniPlayer
import com.pyracube.music.ui.screens.DownloadsScreen
import com.pyracube.music.ui.screens.HomeScreen
import com.pyracube.music.ui.screens.LibraryScreen
import com.pyracube.music.ui.screens.MoreScreen
import com.pyracube.music.ui.screens.PlayerScreen
import com.pyracube.music.ui.screens.QueueScreen
import com.pyracube.music.ui.screens.SearchScreen
import com.pyracube.music.ui.screens.StorageScreen
import com.pyracube.music.ui.theme.PyracubeBackground
import com.pyracube.music.ui.theme.PyracubeTheme
import dev.ffmpegkit_maintained.ytdlp.YtDlp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        YtDlp.init(this)

        setContent {
            PyracubeTheme {
                PyracubeApp()
            }
        }
    }
}

@Composable
fun PyracubeApp() {

    val scope = rememberCoroutineScope()

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var showPlayer by remember {
        mutableStateOf(false)
    }

    var showStorageScreen by remember {
        mutableStateOf(false)
    }

    var showQueueScreen by remember {
        mutableStateOf(false)
    }

    /*
     * Used to trigger a new music scan
     * whenever the selected storage folder changes.
     */
    var musicSyncRequest by remember {
        mutableIntStateOf(0)
    }

    var isRefreshingLibrary by remember {
        mutableStateOf(false)
    }


    val context = LocalContext.current

    // =========================================================
    // PLAYER
    // =========================================================

    val playerManager =
        remember {
            PlayerManager(context)
        }

    val playerState by
    playerManager.playerState.collectAsState()

    // =========================================================
    // MUSIC REPOSITORY
    // =========================================================

    val repository =
        remember {
            MusicRepository(context)
        }

    val songs by
    repository
        .observeAllSongs()
        .collectAsState(initial = emptyList())

    // =========================================================
    // DOWNLOAD REPOSITORY
    // =========================================================

    val downloadRepository =
        remember {
            DownloadRepository(context)
        }

    val downloads by
    downloadRepository
        .observeDownloads()
        .collectAsState(initial = emptyList())

    // =========================================================
    // DOWNLOAD QUEUE CONTROLLER
    // =========================================================

    LaunchedEffect(Unit) {
        DownloadQueueController.getInstance(context).initialize()
    }

    // =========================================================
    // STORAGE
    // =========================================================

    val storageManager =
        remember {
            MusicStorageManager(context)
        }

    // =========================================================
    // MUSIC SYNC
    // =========================================================

    LaunchedEffect(musicSyncRequest) {
        repository.syncMusic()
    }

    // =========================================================
    // MUSIC PERMISSION
    // =========================================================

    val musicPermissionLauncher =
        rememberLauncherForActivityResult(
            contract =
                ActivityResultContracts.RequestPermission()
        ) { granted ->
            // The first scan can run before the user grants permission.
            // Rescan once access is granted so the library (and search) fills up.
            if (granted) {
                musicSyncRequest++
            }
        }

    LaunchedEffect(Unit) {

        val permission =
            musicPermission()

        val granted =
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (!granted) {
            musicPermissionLauncher.launch(permission)
        }
    }

    // =========================================================
    // MEDIA CONTROLLER
    // =========================================================

    var controller by remember {
        mutableStateOf<MediaController?>(null)
    }

    LaunchedEffect(playerManager) {

        val future =
            playerManager.controllerFuture

        future.addListener(
            {
                try {

                    controller =
                        future.get()

                    playerManager.setController(
                        controller!!
                    )

                } catch (e: Exception) {

                    e.printStackTrace()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    // =========================================================
    // FULL PLAYER
    // =========================================================

    if (showPlayer) {

        PlayerScreen(
            playerState = playerState,

            onBack = {
                showPlayer = false
            },

            onPlayPause = {
                playerManager.playPause()
            },

            onPrevious = {
                playerManager.previous()
            },

            onNext = {
                playerManager.next()
            },

            onSeek = { position ->
                playerManager.seekTo(position)
            },

            onToggleShuffle = {
                playerManager.toggleShuffle()
            },

            onCycleRepeat = {
                playerManager.cycleRepeatMode()
            }
        )

        return
    }

    // =========================================================
    // STORAGE SCREEN
    // =========================================================

    if (showStorageScreen) {

        StorageScreen(
            storageManager = storageManager,

            onBack = {
                showStorageScreen = false
            },

            onFolderChanged = {
                musicSyncRequest++
            },

            modifier = Modifier.fillMaxSize()
        )

        return
    }

    if (showQueueScreen) {
        val queueSongs = songs.filter { it.id in playerManager.currentQueueIds }
        QueueScreen(
            songs = queueSongs,
            onReorder = { newIds ->
                scope.launch {
                    com.pyracube.music.data.PlaybackQueueRepository(context).reorderQueue(newIds)
                }
            },
            onBack = { showQueueScreen = false },
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    // =========================================================
    // MAIN APP
    // =========================================================

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = PyracubeBackground
    ) {

        Scaffold(
            containerColor = PyracubeBackground,

            bottomBar = {

                Column {

                    MiniPlayer(
                        playerState = playerState,

                        onClick = {
                            showPlayer = true
                        },

                        onPlayPause = {
                            playerManager.playPause()
                        }
                    )

                    BottomNavigationBar(
                        selectedIndex = selectedTab,

                        onItemSelected = {
                            selectedTab = it
                        }
                    )
                }
            }

        ) { paddingValues ->

            when (selectedTab) {

                // =================================================
                // HOME
                // =================================================

                0 -> {

                    HomeScreen(
                        songs = songs,
                        onNavigateToLibrary = {
                            selectedTab = 2
                        },
                        modifier =
                            Modifier.padding(
                                paddingValues
                            )
                    )
                }

                // =================================================
                // SEARCH
                // =================================================

                1 -> {

                    SearchScreen(
                        songs = songs,
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSongClick = { song, sortedSongs ->

                            controller?.let {

                                playerManager.playSong(
                                    controller = it,
                                    songs = sortedSongs,
                                    selectedSong = song
                                )
                            }
                        },
                        modifier =
                            Modifier.padding(
                                paddingValues
                            )
                    )
                }

                // =================================================
                // LIBRARY
                // =================================================

                2 -> {

                    LibraryScreen(
                        songs = songs,

                        onSongClick = { song, sortedSongs ->

                            controller?.let {

                                playerManager.playSong(
                                    controller = it,
                                    songs = sortedSongs,
                                    selectedSong = song
                                )
                            }
                        },

                        isRefreshing = isRefreshingLibrary,

                        onRefresh = {
                            isRefreshingLibrary = true
                            scope.launch {
                                repository.syncMusic()
                                isRefreshingLibrary = false
                            }
                        },

                        modifier =
                            Modifier.padding(
                                paddingValues
                            )
                    )
                }

                // =================================================
                // DOWNLOADS
                // =================================================

                3 -> {

                    DownloadsScreen(
                        downloads = downloads,
                        downloadRepository = downloadRepository,
                        modifier = Modifier.padding(paddingValues)
                    )

                }

                // =================================================
                // MORE
                // =================================================

                4 -> {

                    val playbackPreferences = remember { PlaybackPreferences(context) }
                    MoreScreen(
                        storageManager = storageManager,
                        playbackPreferences = playbackPreferences,

                        onMusicStorageClick = {
                            showStorageScreen = true
                        },

                        onQueueClick = {
                            showQueueScreen = true
                        },

                        modifier =
                            Modifier.padding(
                                paddingValues
                            )
                    )
                }
            }
        }
    }
}

