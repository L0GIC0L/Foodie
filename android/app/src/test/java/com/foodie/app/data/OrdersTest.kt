package com.foodie.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class OrdersTest {
    @Test fun pricesAreReadAsTheyAreTyped() {
        assertEquals(listOf(1200L, 1250L, 1205L, 1250L, 0L), listOf("12", "12.5", "$12.05", " 12,50 ", "0").map(::centsOf))
        assertEquals(listOf<Long?>(null, null, null, null), listOf("", "12.505", "abc", "-3").map(::centsOf))
        assertEquals("$1,234.05", priceText(123405))
    }

    @Test fun onlyThisMonthCounts() {
        val orders = listOf(Order("2027-01-02", "a", 500), Order("2026-12-31", "b", 700), Order("2027-01-01", "c"))
        assertEquals(500, spent(inMonth(orders, LocalDate.of(2027, 1, 15))))
        assertEquals(1200, spent(orders))
    }

    @Test fun spendingIsSummedByMonthAndPlace() {
        val a = Card("a", "A", "u", orders = listOf(Order("2027-01-09", "x", 500), Order("2026-12-30", "x", 100), Order("2027-01-02", "x", 250)))
        val b = Card("b", "B", "u", orders = listOf(Order("2027-01-05", "y", 900), Order("2026-11-05", "y"), Order("soon", "y", 5)))
        assertEquals(
            listOf(MonthSpending(YearMonth.of(2027, 1), 1650, listOf("B" to 900L, "A" to 750L)), MonthSpending(YearMonth.of(2026, 12), 100, listOf("A" to 100L))),
            spending(listOf(a, b)),
        )
    }

    private fun card(name: String, points: String = "", goal: String = "", favorite: Boolean = false, vararg days: String) =
        Card(name, name, "u", points = points, goal = goal, favorite = favorite, orders = days.map { Order(it, "x") })

    @Test fun favoritesStayFirstInEveryOrder() {
        val cards = listOf(card("B", "90", "100", false, "2027-01-02"), card("A"), card("C", "10", "100", true), card("D", "200", "100", false, "2027-01-03"))
        fun names(sort: CardSort) = arranged(cards, sort).joinToString("") { it.name }
        assertEquals(listOf("CABD", "CDBA", "CDBA"), CardSort.entries.map(::names))
        assertEquals(listOf("A"), arranged(cards, CardSort.NAME, " a ").map { it.name })
    }

    @Test fun ordersAreInTheBackupAndOldBackupsHaveNone() {
        val card = card("A").withOrder(Order("2027-01-01", "old", 1)).withOrder(Order("2027-01-05", "new"))
        assertEquals(listOf("new", "old"), decodeBackup(encodeBackup(listOf(card))).single().orders.map { it.what })
        assertEquals(emptyList<Order>(), decodeBackup("""{"cards":[{"name":"A","url":"u"}]}""").single().orders)
    }

    @Test fun aPresetWhoseWebsiteMovedIsFollowed() {
        fun url(saved: String) = decodeBackup("""{"cards":[{"name":"A","url":"$saved"}]}""").single().url
        assertEquals("https://www.starbucks.com", url("https://app.starbucks.com"))
        assertEquals("https://example.com", url("https://example.com"))
    }
}
