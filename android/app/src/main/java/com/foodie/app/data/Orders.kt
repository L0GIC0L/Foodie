package com.foodie.app.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.YearMonth

/** Something ordered on [day], as 2027-01-31. [cents] is null when the price was not noted. */
@Serializable
data class Order(val day: String, val what: String, val cents: Long? = null)

/** The cents in a typed price such as 12, 12.5, $12.50 or 12,50; null if it is not one. */
fun centsOf(typed: String): Long? {
    val match = Regex("""(\d{1,6})(?:[.,](\d{1,2}))?""").matchEntire(typed.trim().removePrefix("$").trim()) ?: return null
    return match.groupValues[1].toLong() * 100 + match.groupValues[2].padEnd(2, '0').toLong()
}

fun priceText(cents: Long): String = "$%,d.%02d".format(java.util.Locale.US, cents / 100, cents % 100)

fun spent(orders: List<Order>): Long = orders.sumOf { it.cents ?: 0 }

fun inMonth(orders: List<Order>, today: LocalDate): List<Order> = orders.filter { it.day.startsWith(YearMonth.from(today).toString()) }

/** What was paid in [month], and at which restaurants, the most expensive first. */
data class MonthSpending(val month: YearMonth, val cents: Long, val places: List<Pair<String, Long>>)

/** Every month with a price in it, the latest first. */
fun spending(cards: List<Card>): List<MonthSpending> =
    cards.flatMap { card -> card.orders.mapNotNull { o -> o.cents?.let { cents -> monthOf(o.day)?.let { Triple(it, card.name, cents) } } } }
        .groupBy { it.first }
        .map { (month, paid) ->
            val places = paid.groupBy({ it.second }, { it.third }).map { (name, cents) -> name to cents.sum() }.sortedByDescending { it.second }
            MonthSpending(month, places.sumOf { it.second }, places)
        }
        .sortedByDescending { it.month }

private fun monthOf(day: String): YearMonth? = runCatching { YearMonth.from(LocalDate.parse(day)) }.getOrNull()

/** The latest first. */
fun Card.withOrder(order: Order): Card = copy(orders = (listOf(order) + orders).sortedByDescending { it.day })

enum class CardSort(val label: String) { NAME("Name"), REWARD("Closest reward"), RECENT("Last order") }

/** The cards with [query] in their name or notes in the chosen order, favorites always first. */
fun arranged(cards: List<Card>, sort: CardSort, query: String = ""): List<Card> {
    val found = query.trim().let { q -> cards.filter { it.name.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true) } }
    val named = inOrder(found)
    val sorted = when (sort) {
        CardSort.NAME -> named
        CardSort.REWARD -> named.sortedBy { it.toGo() ?: Long.MAX_VALUE }
        CardSort.RECENT -> named.sortedByDescending { it.orders.firstOrNull()?.day ?: "" }
    }
    return sorted.sortedBy { !it.favorite }
}

/** The points still missing for the next reward, or null without a goal. */
private fun Card.toGo(): Long? {
    val goal = goal.trim().toLongOrNull()?.takeIf { it > 0 } ?: return null
    return (goal - (points.trim().toLongOrNull() ?: 0)).coerceAtLeast(0)
}
