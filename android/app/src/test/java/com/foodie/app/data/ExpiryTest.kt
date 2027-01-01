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

    @Test fun everyCouponIsRemindedOnItsOwn() {
        val fries = Coupon("Free fries", "FRY5", day.toString())
        val drink = Coupon("Free drink", expires = day.toString())
        val both = card.copy(expires = "", coupons = listOf(fries, drink, Coupon("Never ends")))
        assertTrue(both.hasLastDay)
        val due = remindersFor(listOf(both), day.minusDays(1), emptySet())
        assertEquals(listOf("Free fries: ends tomorrow", "Free drink: ends tomorrow"), due.map { it.text })
        assertEquals(2, due.map { it.mark }.toSet().size)
        assertTrue(due.all { d -> marksOf(both).any(d.mark::startsWith) })
        assertTrue(remindersFor(listOf(both), day.minusDays(1), due.map { it.mark }.toSet()).isEmpty())
        assertTrue(remindersFor(listOf(both), day.plusDays(1), emptySet()).isEmpty())
        assertFalse(card.copy(expires = "", coupons = listOf(Coupon("Never ends"))).hasLastDay)
    }

    @Test fun theCouponThatEndsNextIsOnTop() {
        fun ends(left: Long) = Coupon("In $left", expires = day.plusDays(left).toString())
        assertEquals(listOf("In 0", "In 9", "Any day", "In -1"), listOf(ends(-1), Coupon("Any day"), ends(9), ends(0)).inOrder(day).map { it.what })
        assertEquals("In 0: ends today", couponText(ends(0), day))
        assertEquals("Ended Jan 30, 2027", endText(ends(-1), day))
        assertEquals("Any day", couponText(Coupon("Any day"), day))
    }

    @Test fun backupsKeepCoupons() {
        val with = card.copy(coupons = listOf(Coupon("Free fries", "FRY5", "2027-01-31")))
        assertEquals(listOf(with), decodeBackup(encodeBackup(listOf(with))))
    }

    @Test fun backupsWithoutADayStillLoad() {
        assertEquals("", decodeBackup("""{"app":"foodie","version":1,"cards":[{"id":"a","name":"A","url":"https://a.com"}]}""").single().expires)
    }
}
