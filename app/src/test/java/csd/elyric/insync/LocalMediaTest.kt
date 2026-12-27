package csd.elyric.insync

import csd.elyric.insync.media.pcmDbfs
import csd.elyric.insync.media.writePcm
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import csd.elyric.insync.feature.meeting.formatMeetingTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaTest {
    @Test
    fun partialWritesPreserveOrderAndExcludeStaleTail() = runBlocking {
        val played = mutableListOf<Short>()
        writePcm(shortArrayOf(-12, 1, 57, 0, 2, 999), 5) { buffer, offset, length ->
            val accepted = minOf(2, length)
            repeat(accepted) { played.add(buffer[offset + it]) }
            accepted
        }
        assertEquals(listOf<Short>(-12, 1, 57, 0, 2), played)
    }

    @Test
    fun cancellationStopsPlaybackBeforeTheNextWrite() = runBlocking {
        var writes = 0
        launch {
            writePcm(shortArrayOf(3, 5, 7), 3) { _, _, _ ->
                writes++
                cancel()
                1
            }
        }.join()
        assertEquals(1, writes)
    }

    @Test(expected = IllegalStateException::class)
    fun stalledOutputDoesNotSpinForever() = runBlocking {
        writePcm(shortArrayOf(1), 1) { _, _, _ -> 0 }
    }

    @Test
    fun timeKeepsHoursInLongMeetings() {
        assertEquals("00:00", formatMeetingTime(0))
        assertEquals("59:59", formatMeetingTime(3599))
        assertEquals("1:00:00", formatMeetingTime(3600))
    }

    @Test
    fun silenceIsClampedToMinusSixtyDbfs() {
        assertEquals(-60, pcmDbfs(shortArrayOf(0, 0, 0)))
        assertEquals(-60, pcmDbfs(shortArrayOf(Short.MIN_VALUE), 0))
    }

    @Test
    fun shortReadIgnoresLoudSamplesFromPreviousBuffer() {
        assertEquals(-60, pcmDbfs(shortArrayOf(0, 0, Short.MAX_VALUE), 2))
        assertEquals(-60, pcmDbfs(shortArrayOf(), 1))
        assertEquals(0, pcmDbfs(shortArrayOf(Short.MIN_VALUE), 1))
    }

    @Test
    fun fullScalePcmIsApproximatelyZeroDbfs() {
        assertEquals(0, pcmDbfs(shortArrayOf(Short.MAX_VALUE, Short.MAX_VALUE)))
    }

    @Test
    fun halfScalePcmIsApproximatelyMinusSixDbfs() {
        val level = pcmDbfs(shortArrayOf(16_384, 16_384))
        assertEquals(-6, level)
    }
}
