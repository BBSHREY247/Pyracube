package com.pyracube.music

import com.pyracube.music.data.PlaybackQueueEntity
import org.junit.Assert.*
import org.junit.Test

class SmartShuffleTest {

    @Test
    fun testEntityDefaults() {
        val entity = PlaybackQueueEntity()
        assertEquals("[]", entity.songIds)
        assertEquals("[]", entity.shuffleSongIds)
        assertEquals("[]", entity.shuffleCompletedIds)
        assertFalse(entity.shuffleEnabled)
        assertEquals("OFF", entity.repeatMode)
    }

    @Test
    fun testShuffleBagCycleLogic() {
        val baseQueue = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, 9L, 10L)
        val currentSong = 3L
        val completed = mutableListOf<Long>()

        // Cycle 1:
        val remaining = baseQueue.filter { it !in completed && it != currentSong }.shuffled()
        val cycle1 = listOf(currentSong) + remaining

        // Verify all 10 songs are present exactly once
        assertEquals(10, cycle1.size)
        assertEquals(baseQueue.toSet(), cycle1.toSet())
        assertEquals(currentSong, cycle1[0])

        // Play 3 songs: 3, cycle1[1], cycle1[2]
        completed.add(cycle1[0])
        completed.add(cycle1[1])
        completed.add(cycle1[2])

        // Current song is now cycle1[3]
        val activeSong = cycle1[3]

        // Toggle OFF then ON again:
        // Completed: 3 songs. Active: 1 song. Remaining: 6 songs.
        val uncompletedRemaining = baseQueue.filter { it !in completed && it != activeSong }.shuffled()
        val restoredCycle = completed + listOf(activeSong) + uncompletedRemaining

        assertEquals(10, restoredCycle.size)
        assertEquals(baseQueue.toSet(), restoredCycle.toSet())
        assertEquals(3, restoredCycle.indexOf(activeSong))
        // Verify completed songs are before activeSong and no completed song is in remaining
        for (comp in completed) {
            assertTrue(restoredCycle.indexOf(comp) < restoredCycle.indexOf(activeSong))
        }
    }
}
