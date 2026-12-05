package com.pyracube.music.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class AdvanceResult(
    val songId: Long?,
    val queueIndex: Int,
    val isNewCycle: Boolean = false,
    val newShuffleSongIds: List<Long>? = null
)

data class PreviousResult(
    val songId: Long?,
    val queueIndex: Int
)

class PlaybackQueueRepository(
    context: Context
) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val queueDao = database.playbackQueueDao()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun observeQueue(): Flow<PlaybackQueueEntity?> {
        return queueDao.observeQueue(PlaybackQueueEntity.ACTIVE_QUEUE_ID)
    }

    suspend fun getQueue(): PlaybackQueueEntity? {
        return queueDao.getQueue(PlaybackQueueEntity.ACTIVE_QUEUE_ID)
    }

    /**
     * Start a new queue from the given songs.
     * This replaces any existing active queue.
     */
    suspend fun startQueue(
        songIds: List<Long>,
        startIndex: Int,
        contextType: String = PlaybackQueueEntity.CONTEXT_LIBRARY,
        contextId: String = ""
    ) = withContext(Dispatchers.IO) {
        val queue = PlaybackQueueEntity(
            id = PlaybackQueueEntity.ACTIVE_QUEUE_ID,
            songIds = songIds.toJsonArray(),
            shuffleSongIds = "[]",
            currentIndex = startIndex,
            shuffleEnabled = false,
            repeatMode = PlaybackQueueEntity.REPEAT_OFF,
            shuffleCompletedIds = "[]",
            position = 0L,
            contextType = contextType,
            contextId = contextId
        )
        queueDao.saveQueue(queue)
    }

    /**
     * Get the ordered base song IDs from the queue.
     */
    suspend fun getSongIds(): List<Long> {
        val queue = getQueue() ?: return emptyList()
        return queue.songIds.fromJsonArray()
    }

    /**
     * Get the active shuffled song IDs from the queue.
     */
    suspend fun getShuffleSongIds(): List<Long> {
        val queue = getQueue() ?: return emptyList()
        return queue.shuffleSongIds.fromJsonArray()
    }

    /**
     * Get active song IDs according to current shuffle state.
     */
    suspend fun getActiveSongIds(): List<Long> {
        val queue = getQueue() ?: return emptyList()
        val shuffleIds = queue.shuffleSongIds.fromJsonArray()
        return if (queue.shuffleEnabled && shuffleIds.isNotEmpty()) {
            shuffleIds
        } else {
            queue.songIds.fromJsonArray()
        }
    }

    /**
     * Get the current song ID.
     */
    suspend fun getCurrentSongId(): Long? {
        val queue = getQueue() ?: return null
        val ids = getActiveSongIds()
        if (queue.currentIndex !in ids.indices) return null
        return ids[queue.currentIndex]
    }

    /**
     * Enable shuffle mode.
     * Preserves base queue, current song, and already completed songs in this cycle.
     * Remaining uncompleted songs are randomized.
     */
    suspend fun enableShuffle(): PlaybackQueueEntity = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext PlaybackQueueEntity()
        val allIds = queue.songIds.fromJsonArray()
        val currentSongId = getCurrentSongId()

        val completed = queue.shuffleCompletedIds.fromJsonArray().toMutableList()
        if (currentSongId != null) {
            completed.remove(currentSongId)
        }

        val shuffleOrder: List<Long>
        val newIndex: Int

        // If cycle was already exhausted, start a fresh cycle
        if (allIds.isNotEmpty() && completed.size >= allIds.size) {
            completed.clear()
            val remaining = allIds.filter { it != currentSongId }.shuffled()
            shuffleOrder = if (currentSongId != null) listOf(currentSongId) + remaining else allIds.shuffled()
            newIndex = 0
        } else {
            val remaining = allIds.filter { it !in completed && it != currentSongId }.shuffled()
            shuffleOrder = completed + (if (currentSongId != null) listOf(currentSongId) else emptyList()) + remaining
            newIndex = if (currentSongId != null) {
                val idx = shuffleOrder.indexOf(currentSongId)
                if (idx >= 0) idx else 0
            } else {
                0
            }
        }

        val updatedQueue = queue.copy(
            shuffleEnabled = true,
            shuffleSongIds = shuffleOrder.toJsonArray(),
            shuffleCompletedIds = completed.toJsonArray(),
            currentIndex = newIndex
        )
        queueDao.saveQueue(updatedQueue)
        updatedQueue
    }

    /**
     * Disable shuffle mode.
     * Restores original queue ordering, preserves current playing song and position.
     * Keeps shuffle history intact.
     */
    suspend fun disableShuffle(): PlaybackQueueEntity = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext PlaybackQueueEntity()
        val currentSongId = getCurrentSongId()
        val baseIds = queue.songIds.fromJsonArray()

        val baseIndex = if (currentSongId != null) {
            val idx = baseIds.indexOf(currentSongId)
            if (idx >= 0) idx else 0
        } else {
            0
        }

        val updatedQueue = queue.copy(
            shuffleEnabled = false,
            currentIndex = baseIndex
        )
        queueDao.saveQueue(updatedQueue)
        updatedQueue
    }

    /**
     * Start a new shuffle cycle when all songs have completed.
     */
    suspend fun startNewShuffleCycle(): PlaybackQueueEntity = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext PlaybackQueueEntity()
        val allIds = queue.songIds.fromJsonArray()
        val newOrder = allIds.shuffled()

        val updatedQueue = queue.copy(
            shuffleSongIds = newOrder.toJsonArray(),
            shuffleCompletedIds = "[]",
            currentIndex = 0
        )
        queueDao.saveQueue(updatedQueue)
        updatedQueue
    }

    /**
     * Mark a song as completed in the shuffle cycle.
     */
    suspend fun markShuffleCompleted(songId: Long) = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext
        val completed = queue.shuffleCompletedIds.fromJsonArray().toMutableList()
        if (!completed.contains(songId)) {
            completed.add(songId)
            queueDao.updateShuffleCompletedIds(
                PlaybackQueueEntity.ACTIVE_QUEUE_ID,
                completed.toJsonArray()
            )
        }
    }

    /**
     * Advance to the next song in the queue.
     * Returns the next song info or null if queue is done.
     */
    suspend fun advanceToNext(): AdvanceResult = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext AdvanceResult(null, 0)

        if (!queue.shuffleEnabled) {
            val allIds = queue.songIds.fromJsonArray()
            if (allIds.isEmpty()) return@withContext AdvanceResult(null, 0)

            val nextIndex = queue.currentIndex + 1
            return@withContext when {
                nextIndex < allIds.size -> {
                    queueDao.updateCurrentIndex(PlaybackQueueEntity.ACTIVE_QUEUE_ID, nextIndex)
                    AdvanceResult(allIds[nextIndex], nextIndex)
                }
                queue.repeatMode == PlaybackQueueEntity.REPEAT_ALL -> {
                    queueDao.updateCurrentIndex(PlaybackQueueEntity.ACTIVE_QUEUE_ID, 0)
                    AdvanceResult(allIds[0], 0)
                }
                else -> {
                    AdvanceResult(null, allIds.size)
                }
            }
        }

        // Shuffle is ON
        val shuffleIds = queue.shuffleSongIds.fromJsonArray()
        if (shuffleIds.isEmpty()) return@withContext AdvanceResult(null, 0)

        val nextIndex = queue.currentIndex + 1
        if (nextIndex < shuffleIds.size) {
            queueDao.updateCurrentIndex(PlaybackQueueEntity.ACTIVE_QUEUE_ID, nextIndex)
            return@withContext AdvanceResult(shuffleIds[nextIndex], nextIndex)
        }

        // Reached end of current shuffle cycle
        if (queue.repeatMode == PlaybackQueueEntity.REPEAT_ALL) {
            val allIds = queue.songIds.fromJsonArray()
            val newOrder = allIds.shuffled()
            val updated = queue.copy(
                shuffleSongIds = newOrder.toJsonArray(),
                shuffleCompletedIds = "[]",
                currentIndex = 0
            )
            queueDao.saveQueue(updated)
            return@withContext AdvanceResult(newOrder.getOrNull(0), 0, isNewCycle = true, newShuffleSongIds = newOrder)
        }

        AdvanceResult(null, shuffleIds.size)
    }

    /**
     * Go back to the previous song.
     * In shuffle mode, steps backward in shuffle order.
     */
    suspend fun goToPrevious(): PreviousResult = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext PreviousResult(null, 0)

        if (!queue.shuffleEnabled) {
            val allIds = queue.songIds.fromJsonArray()
            if (allIds.isEmpty()) return@withContext PreviousResult(null, 0)

            val prevIndex = if (queue.currentIndex > 0) {
                queue.currentIndex - 1
            } else if (queue.repeatMode == PlaybackQueueEntity.REPEAT_ALL) {
                allIds.lastIndex.coerceAtLeast(0)
            } else {
                0
            }
            queueDao.updateCurrentIndex(PlaybackQueueEntity.ACTIVE_QUEUE_ID, prevIndex)
            return@withContext PreviousResult(allIds.getOrNull(prevIndex), prevIndex)
        }

        // Shuffle is ON: navigate back along shuffle history
        val shuffleIds = queue.shuffleSongIds.fromJsonArray()
        if (shuffleIds.isEmpty()) return@withContext PreviousResult(null, 0)

        val prevIndex = if (queue.currentIndex > 0) {
            queue.currentIndex - 1
        } else if (queue.repeatMode == PlaybackQueueEntity.REPEAT_ALL) {
            shuffleIds.lastIndex.coerceAtLeast(0)
        } else {
            0
        }
        queueDao.updateCurrentIndex(PlaybackQueueEntity.ACTIVE_QUEUE_ID, prevIndex)
        PreviousResult(shuffleIds.getOrNull(prevIndex), prevIndex)
    }

    /**
     * Cycle repeat mode: OFF → ALL → ONE → OFF
     */
    suspend fun cycleRepeatMode(): PlaybackQueueEntity = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext PlaybackQueueEntity()
        val newMode = when (queue.repeatMode) {
            PlaybackQueueEntity.REPEAT_OFF -> PlaybackQueueEntity.REPEAT_ALL
            PlaybackQueueEntity.REPEAT_ALL -> PlaybackQueueEntity.REPEAT_ONE
            else -> PlaybackQueueEntity.REPEAT_OFF
        }
        val updated = queue.copy(repeatMode = newMode)
        queueDao.saveQueue(updated)
        updated
    }

    /**
     * Update the current playback position.
     * Throttled to avoid excessive writes.
     */
    private var lastPositionSave = 0L

    suspend fun updatePosition(position: Long) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - lastPositionSave < 3000) return@withContext
        lastPositionSave = now
        queueDao.updatePosition(PlaybackQueueEntity.ACTIVE_QUEUE_ID, position)
    }

    /**
     * Force-save position (for pause/stop events).
     */
    suspend fun savePosition(position: Long) = withContext(Dispatchers.IO) {
        lastPositionSave = System.currentTimeMillis()
        queueDao.updatePosition(PlaybackQueueEntity.ACTIVE_QUEUE_ID, position)
    }

    /**
     * Reorder the base songIds of the active queue.
     */
    suspend fun reorderQueue(newIds: List<Long>) = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext
        val updated = queue.copy(songIds = newIds.toJsonArray())
        queueDao.saveQueue(updated)
    }

    /**
     * Clear the active queue.
     */
    suspend fun clearQueue() = withContext(Dispatchers.IO) {
        queueDao.deleteQueue(PlaybackQueueEntity.ACTIVE_QUEUE_ID)
    }

    /**
     * Check if all songs in the shuffle cycle have completed.
     */
    suspend fun isCycleCompleted(): Boolean = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext false
        val allIds = queue.songIds.fromJsonArray()
        if (allIds.isEmpty()) return@withContext false
        val completed = queue.shuffleCompletedIds.fromJsonArray().toSet()
        allIds.all { it in completed }
    }

    /**
     * Remove a song from the queue (e.g., if deleted from library).
     */
    suspend fun removeSongFromQueue(songId: Long) = withContext(Dispatchers.IO) {
        val queue = getQueue() ?: return@withContext
        val ids = queue.songIds.fromJsonArray().toMutableList()
        val removedIndex = ids.indexOf(songId)
        if (removedIndex != -1) {
            ids.remove(songId)
        }

        val shuffleIds = queue.shuffleSongIds.fromJsonArray().toMutableList()
        val removedShuffleIndex = shuffleIds.indexOf(songId)
        if (removedShuffleIndex != -1) {
            shuffleIds.remove(songId)
        }

        val completed = queue.shuffleCompletedIds.fromJsonArray().toMutableList()
        completed.remove(songId)

        val activeList = if (queue.shuffleEnabled) shuffleIds else ids
        val newIndex = when {
            queue.currentIndex >= activeList.size -> (activeList.size - 1).coerceAtLeast(0)
            else -> queue.currentIndex
        }

        queueDao.saveQueue(
            queue.copy(
                songIds = ids.toJsonArray(),
                shuffleSongIds = shuffleIds.toJsonArray(),
                currentIndex = newIndex,
                shuffleCompletedIds = completed.toJsonArray()
            )
        )
    }

    // --- JSON helpers ---

    private fun List<Long>.toJsonArray(): String {
        val array = JSONArray()
        forEach { array.put(it) }
        return array.toString()
    }

    private fun String.fromJsonArray(): List<Long> {
        return try {
            val array = JSONArray(this)
            (0 until array.length()).map { array.getLong(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
