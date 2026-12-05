package com.pyracube.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.pyracube.music.data.AppDatabase
import com.pyracube.music.data.PlaybackQueueEntity
import com.pyracube.music.data.PlaybackQueueRepository
import com.pyracube.music.data.PlaybackPreferences
import com.pyracube.music.data.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class PlayerManager(context: Context) {

    private val appContext = context.applicationContext

    private val sessionToken = SessionToken(
        appContext,
        ComponentName(
            appContext,
            MusicPlaybackService::class.java
        )
    )

    val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(
            appContext,
            sessionToken
        ).buildAsync()

    private val _playerState =
        MutableStateFlow(PlayerState())

    val playerState: StateFlow<PlayerState> =
        _playerState.asStateFlow()

    private var controller: MediaController? = null

    private val scope =
        CoroutineScope(Dispatchers.Main)

    private var positionJob: Job? = null

    private val queueRepository =
        PlaybackQueueRepository(appContext)

    private val playbackPreferences =
        PlaybackPreferences(appContext)

    private var songDao = AppDatabase
        .getInstance(appContext).songDao()

    private var queueDao = AppDatabase
        .getInstance(appContext).playbackQueueDao()

    // Track whether the current transition was user-initiated
    private var userInitiatedTransition = false

    // In-memory cache of current queue song IDs for quick access
    private var currentQueueSongIds = listOf<Long>()

    val currentQueueIds: List<Long> get() = currentQueueSongIds

    // Position save job
    private var positionSaveJob: Job? = null

    fun setController(
        mediaController: MediaController
    ) {
        controller = mediaController

        mediaController.addListener(
            object : Player.Listener {

                override fun onIsPlayingChanged(
                    isPlaying: Boolean
                ) {
                    updateState()
                }

                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int
                ) {
                    handleMediaItemTransition(reason)
                }

                override fun onPlaybackStateChanged(
                    playbackState: Int
                ) {
                    handlePlaybackStateChange(playbackState)
                    updateState()
                }
            }
        )

        updateState()
        startPositionUpdates()
        startPositionSaveJob()
        restoreState()
    }

    /**
     * Play a song from the Library with the given queue order.
     */
    fun playSong(
        controller: MediaController,
        songs: List<SongEntity>,
        selectedSong: SongEntity
    ) {
        val mediaItems = songs.map { song ->
            buildMediaItem(song)
        }

        val selectedIndex = songs.indexOfFirst {
            it.id == selectedSong.id
        }

        if (selectedIndex == -1) return

        currentQueueSongIds = songs.map { it.id }

        // Save queue to Room
        scope.launch {
            queueRepository.startQueue(
                songIds = currentQueueSongIds,
                startIndex = selectedIndex,
                contextType = PlaybackQueueEntity.CONTEXT_LIBRARY,
                contextId = "all_songs"
            )
        }

        controller.setMediaItems(
            mediaItems,
            selectedIndex,
            0L
        )

        controller.prepare()
        controller.play()
    }

    fun playPause() {
        controller?.let {
            if (it.isPlaying) {
                it.pause()
                scope.launch {
                    queueRepository.savePosition(it.currentPosition)
                }
            } else {
                it.play()
            }
        }
    }

    fun next() {
        val ctrl = controller ?: return
        scope.launch {
            val advance = queueRepository.advanceToNext()
            if (advance.songId == null) {
                // Queue finished
                Log.i("PlayerManager", "Queue finished on Next")
                queueRepository.savePosition(0L)
                updateState()
                return@launch
            }

            userInitiatedTransition = true

            if (advance.isNewCycle && advance.newShuffleSongIds != null) {
                // A new shuffle cycle was created
                val songs = loadSongs(advance.newShuffleSongIds)
                val mediaItems = songs.map { buildMediaItem(it) }
                ctrl.setMediaItems(mediaItems, 0, 0L)
                ctrl.prepare()
                ctrl.play()
            } else {
                ctrl.seekTo(advance.queueIndex, 0L)
                ctrl.play()
            }
            updateState()
        }
    }

    fun previous() {
        val ctrl = controller ?: return
        if (ctrl.currentPosition > 3000L) {
            ctrl.seekTo(0L)
            ctrl.play()
            return
        }

        scope.launch {
            val prev = queueRepository.goToPrevious()
            if (prev.songId != null) {
                userInitiatedTransition = true
                ctrl.seekTo(prev.queueIndex, 0L)
                ctrl.play()
                updateState()
            }
        }
    }

    fun pause() {
        controller?.pause()
        scope.launch {
            controller?.let {
                queueRepository.savePosition(it.currentPosition)
            }
        }
    }

    fun resume() {
        controller?.play()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun toggleShuffle() {
        val ctrl = controller ?: return
        scope.launch {
            val queue = queueRepository.getQueue() ?: return@launch
            val isEnabling = !queue.shuffleEnabled
            val currentPos = ctrl.currentPosition
            val isPlaying = ctrl.isPlaying

            if (isEnabling) {
                val updatedQueue = queueRepository.enableShuffle()
                val shuffleIds = updatedQueue.shuffleSongIds.fromJsonArray()
                val songs = loadSongs(shuffleIds)
                val mediaItems = songs.map { buildMediaItem(it) }
                val newIndex = updatedQueue.currentIndex.coerceIn(0, mediaItems.lastIndex)

                userInitiatedTransition = true
                ctrl.setMediaItems(mediaItems, newIndex, currentPos)
                if (isPlaying) ctrl.play()
            } else {
                val updatedQueue = queueRepository.disableShuffle()
                val baseIds = updatedQueue.songIds.fromJsonArray()
                val songs = loadSongs(baseIds)
                val mediaItems = songs.map { buildMediaItem(it) }
                val newIndex = updatedQueue.currentIndex.coerceIn(0, mediaItems.lastIndex)

                userInitiatedTransition = true
                ctrl.setMediaItems(mediaItems, newIndex, currentPos)
                if (isPlaying) ctrl.play()
            }
            updateState()
        }
    }

    fun cycleRepeatMode() {
        scope.launch {
            val updatedQueue = queueRepository.cycleRepeatMode()
            controller?.let { ctrl ->
                if (updatedQueue.repeatMode == PlaybackQueueEntity.REPEAT_ONE) {
                    ctrl.repeatMode = Player.REPEAT_MODE_ONE
                } else {
                    ctrl.repeatMode = Player.REPEAT_MODE_OFF
                }
            }
            updateState()
        }
    }

    private fun handleMediaItemTransition(reason: Int) {
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
            return // Playlist change or reordering, not an automatic completion
        }

        val ctrl = controller ?: return

        scope.launch {
            val queue = queueRepository.getQueue() ?: return@launch
            val isShuffle = queue.shuffleEnabled
            val activeIds = if (isShuffle) {
                queue.shuffleSongIds.fromJsonArray()
            } else {
                queue.songIds.fromJsonArray()
            }

            // Natural transition: the previous song reached the end and finished playing
            if (!userInitiatedTransition && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                if (queue.currentIndex in activeIds.indices) {
                    val completedSongId = activeIds[queue.currentIndex]
                    if (isShuffle) {
                        queueRepository.markShuffleCompleted(completedSongId)
                    }
                }
            }

            val currentId = getCurrentSongId(ctrl) ?: return@launch
            val newIndex = activeIds.indexOf(currentId)

            if (newIndex >= 0) {
                queueDao.updateCurrentIndex(
                    PlaybackQueueEntity.ACTIVE_QUEUE_ID,
                    newIndex
                )
            }

            userInitiatedTransition = false
            updateState()
        }
    }

    private fun handlePlaybackStateChange(playbackState: Int) {
        if (playbackState != Player.STATE_ENDED) return

        val ctrl = controller ?: return

        scope.launch {
            val queue = queueRepository.getQueue() ?: return@launch
            val isShuffle = queue.shuffleEnabled
            val activeIds = if (isShuffle) {
                queue.shuffleSongIds.fromJsonArray()
            } else {
                queue.songIds.fromJsonArray()
            }
            if (activeIds.isEmpty()) return@launch

            // The last track in the playlist genuinely finished playing
            val lastTrackId = activeIds.getOrNull(queue.currentIndex) ?: activeIds.last()
            if (isShuffle) {
                queueRepository.markShuffleCompleted(lastTrackId)
            }

            when (queue.repeatMode) {
                PlaybackQueueEntity.REPEAT_ONE -> {
                    ctrl.seekTo(0L)
                    ctrl.play()
                }
                PlaybackQueueEntity.REPEAT_ALL -> {
                    if (isShuffle) {
                        // All songs in the shuffle cycle completed! Start a new cycle!
                        val newCycleQueue = queueRepository.startNewShuffleCycle()
                        val newIds = newCycleQueue.shuffleSongIds.fromJsonArray()
                        val songs = loadSongs(newIds)
                        val mediaItems = songs.map { buildMediaItem(it) }
                        ctrl.setMediaItems(mediaItems, 0, 0L)
                        ctrl.prepare()
                        ctrl.play()
                    } else {
                        queueDao.updateCurrentIndex(
                            PlaybackQueueEntity.ACTIVE_QUEUE_ID,
                            0
                        )
                        ctrl.seekTo(0, 0L)
                        ctrl.play()
                    }
                }
                else -> {
                    if (isShuffle) {
                        // Reshuffle and start playing again
                        val newCycleQueue = queueRepository.startNewShuffleCycle()
                        val newIds = newCycleQueue.shuffleSongIds.fromJsonArray()
                        val songs = loadSongs(newIds)
                        val mediaItems = songs.map { buildMediaItem(it) }
                        delay(playbackPreferences.getDelayMs())
                        ctrl.setMediaItems(mediaItems, 0, 0L)
                        ctrl.prepare()
                        ctrl.play()
                    } else {
                        // Queue finished
                        Log.i("PlayerManager", "Queue finished")
                        queueRepository.savePosition(0L)
                    }
                }
            }
            updateState()
        }
    }

    private fun updateState() {
        val mediaController = controller ?: return
        val metadata = mediaController.mediaMetadata

        scope.launch {
            val queue = queueRepository.getQueue()
            _playerState.value = PlayerState(
                title = metadata.title?.toString() ?: "Nothing Playing",
                artist = metadata.artist?.toString() ?: "Choose a song to start listening",
                artworkUri = metadata.artworkUri?.toString(),
                isPlaying = mediaController.isPlaying,
                position = mediaController.currentPosition,
                duration = if (mediaController.duration > 0) mediaController.duration else 0L,
                shuffleEnabled = queue?.shuffleEnabled ?: false,
                repeatMode = queue?.repeatMode ?: PlaybackQueueEntity.REPEAT_OFF,
                hasQueue = queue != null
            )
        }
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                updateState()
                delay(500)
            }
        }
    }

    private fun startPositionSaveJob() {
        positionSaveJob?.cancel()
        positionSaveJob = scope.launch {
            while (isActive) {
                delay(5000)
                controller?.let { ctrl ->
                    if (ctrl.isPlaying) {
                        queueRepository.updatePosition(ctrl.currentPosition)
                    }
                }
            }
        }
    }

    private fun restoreState() {
        scope.launch {
            val queue = queueRepository.getQueue() ?: return@launch
            val isShuffle = queue.shuffleEnabled
            val shuffleIds = queue.shuffleSongIds.fromJsonArray()
            val activeIds = if (isShuffle && shuffleIds.isNotEmpty()) {
                shuffleIds
            } else {
                queue.songIds.fromJsonArray()
            }
            if (activeIds.isEmpty()) return@launch

            currentQueueSongIds = activeIds

            // Load songs safely from Room
            val songs = loadSongs(activeIds)
            if (songs.isEmpty()) return@launch

            val mediaItems = songs.map { buildMediaItem(it) }
            val restoreIndex = queue.currentIndex.coerceIn(0, songs.lastIndex)
            val restorePosition = queue.position.coerceAtLeast(0L)

            val ctrl = controller ?: return@launch
            ctrl.setMediaItems(mediaItems, restoreIndex, restorePosition)
            ctrl.prepare()

            // Sync repeat mode with Media3
            if (queue.repeatMode == PlaybackQueueEntity.REPEAT_ONE) {
                ctrl.repeatMode = Player.REPEAT_MODE_ONE
            } else {
                ctrl.repeatMode = Player.REPEAT_MODE_OFF
            }

            updateState()
        }
    }

    private suspend fun loadSongs(ids: List<Long>): List<SongEntity> {
        val songs = mutableListOf<SongEntity>()
        for (id in ids) {
            val song = songDao.getSongById(id)
            if (song != null) {
                songs.add(song)
            }
        }
        return songs
    }

    private fun getCurrentSongId(ctrl: MediaController): Long? {
        val mediaId = ctrl.currentMediaItem?.mediaId ?: return null
        return mediaId.toLongOrNull()
    }

    private fun buildMediaItem(song: SongEntity): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)

        if (!song.artworkUri.isNullOrBlank()) {
            val artworkFile = File(song.artworkUri)
            if (artworkFile.exists()) {
                metadataBuilder.setArtworkUri(Uri.fromFile(artworkFile))
            }
        }

        return MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun String.fromJsonArray(): List<Long> {
        return try {
            val array = org.json.JSONArray(this)
            (0 until array.length()).map { array.getLong(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
