package com.foodie.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupLogTest {
    private val day = LocalDate.of(2027, 1, 1)
    private val cards = listOf(Card("a", "A", "https://a.com"), Card("b", "B", "https://b.com"))
    private val changed = cards.map { it.copy(points = "10") }
    private val log = BackupLog(day, BackupLog.contentOf(cards))

    @Test fun aBackupIsDueAfterAMonthAndOnlyForSomethingNew() {
        assertFalse(log.isDue(changed, day.plusDays(29)))
        assertTrue(log.isDue(changed, day.plusDays(30)))
        assertFalse(log.isDue(cards, day.plusDays(300)))
        assertFalse(log.isDue(cards.reversed(), day.plusDays(300)))
        assertFalse(log.isDue(emptyList(), day.plusDays(300)))
    }

    @Test fun withoutAnyBackupOneIsMissedAfterAMonth() {
        assertFalse(BackupLog(day).isDue(cards, day))
        assertTrue(BackupLog(day).isDue(cards, day.plusDays(30)))
        assertTrue("only on this phone" in backupText(BackupLog(day), day))
    }

    @Test fun laterKeepsItAwayForAMonth() {
        val put = log.later(day.plusDays(40))
        assertFalse(put.isDue(changed, day.plusDays(69)))
        assertTrue(put.isDue(changed, day.plusDays(70)))
        assertEquals(day, put.day)
    }
}
