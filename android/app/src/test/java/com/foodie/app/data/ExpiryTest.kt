package com.foodie.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpiryTest {
    private val day = LocalDate.of(2027, 1, 31)
    private val card = Card("a", "Chipotle", "https://www.chipotle.com", expires = day.toString())

    @Test fun theTextSaysHowLongIsLeft() {
        assertEquals("Points run out Jan 31, 2027", expiryText(card, day.minusDays(60)))
        assertEquals("Points run out in 7 days", expiryText(card, day.minusDays(7)))
        assertEquals("Points run out tomorrow", expiryText(card, day.minusDays(1)))
        assertEquals("Points run out today", expiryText(card, day))
        assertEquals("Points ran out Jan 31, 2027", expiryText(card, day.plusDays(1)))
        assertNull(expiryText(card.copy(expires = ""), day))
        assertNull(expiryText(card.copy(expires = "soon"), day))
        assertTrue(runsOutSoon(card, day.minusDays(7)))
        assertFalse(runsOutSoon(card, day.minusDays(8)))
    }

    @Test fun eachCardIsRemindedAWeekAndADayBefore() {
        val told = mutableSetOf<String>()
        val given = (30L downTo -5L).filter { left ->
            remindersFor(listOf(card), day.minusDays(left), told).onEach { told += it.mark }.isNotEmpty()
        }
        assertEquals(listOf(7L, 1L), given)
    }

    @Test fun aNewDayIsRemindedAgainAndAMissedOneOnce() {
        val told = remindersFor(listOf(card), day, emptySet()).map { it.mark }.toSet()
        assertEquals(1, told.size)
        assertTrue(remindersFor(listOf(card), day, told).isEmpty())
        val later = card.copy(expires = day.plusDays(3).toString())
        assertEquals(1, remindersFor(listOf(later), day, told).size)
    }

    @Test fun backupsWithoutADayStillLoad() {
        assertEquals("", decodeBackup("""{"app":"foodie","version":1,"cards":[{"id":"a","name":"A","url":"https://a.com"}]}""").single().expires)
    }
}
