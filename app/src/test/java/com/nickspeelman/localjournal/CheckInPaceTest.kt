package com.nickspeelman.localjournal

import com.nickspeelman.localjournal.notifications.CheckInPace
import org.junit.Assert.assertEquals
import org.junit.Test

class CheckInPaceTest {
    @Test
    fun unansweredPromptCountsOnceAfterItsDeadline() {
        val pending = CheckInPace(missed = 4, pendingUntil = 100)
        assertEquals(pending, pending.settle(99))
        val reduced = pending.settle(100)
        assertEquals(1, reduced.level)
        assertEquals(reduced, reduced.settle(101))
        assertEquals(2, CheckInPace(9, 100).settle(100).level)
        assertEquals(3, CheckInPace(12, 100).settle(100).level)
    }

    @Test
    fun recoveryNeedsFreshDistinctDaysWithinSevenDaysForEachStep() {
        val paused = CheckInPace(missed = 13)
        val twoDays = paused.checkIn(1).checkIn(1).checkIn(8).checkIn(9)
        assertEquals(3, twoDays.level)
        val weekly = twoDays.checkIn(10)
        assertEquals(2, weekly.level)
        assertEquals(2, weekly.checkIn(10).checkIn(11).level)
        val reduced = weekly.checkIn(11).checkIn(12).checkIn(13)
        assertEquals(1, reduced.level)
        assertEquals(0, reduced.checkIn(14).checkIn(15).checkIn(16).level)
    }
}
