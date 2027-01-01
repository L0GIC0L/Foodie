package com.foodie.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The days before the last one on which a reminder is due. */
val REMIND_BEFORE = listOf(7, 1)

private val short = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

fun LocalDate.asText(): String = format(short)

internal fun dayOf(text: String): LocalDate? = text.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** The last day of the points, or null if there is none. */
val Card.lastDay: LocalDate? get() = dayOf(expires)

/** "Points run out in 5 days", or null without a last day. */
fun expiryText(card: Card, today: LocalDate): String? {
    val day = card.lastDay ?: return null
    return when (val left = ChronoUnit.DAYS.between(today, day)) {
        in Long.MIN_VALUE..-1 -> "Points ran out ${day.asText()}"
        0L -> "Points run out today"
        1L -> "Points run out tomorrow"
        in 2..30 -> "Points run out in $left days"
        else -> "Points run out ${day.asText()}"
    }
}

/** Whether the points run out within the time of the first reminder, or have already. */
fun runsOutSoon(card: Card, today: LocalDate): Boolean = isSoon(card.lastDay, today)

internal fun isSoon(day: LocalDate?, today: LocalDate): Boolean = day != null && ChronoUnit.DAYS.between(today, day) <= REMIND_BEFORE.max()

/** Whether there is a day on [card] to be reminded of. */
val Card.hasLastDay: Boolean get() = expires.isNotBlank() || coupons.any { it.expires.isNotBlank() }

/** A reminder that is due: what it says, and the mark that says it was given. */
data class Reminder(val card: Card, val text: String, val mark: String)

/** What the marks of the days on [card] begin with. */
fun marksOf(card: Card): List<String> = listOf(mark(card, card.expires)) + card.coupons.map { mark(card, it.expires, it) }

private fun mark(card: Card, day: String, coupon: Coupon? = null) = "${card.id}|$day|" + if (coupon == null) "" else "${coupon.what}|"

/** The reminders that are due [today] and not yet in [told]. A phone that was off gives only the latest one it missed. */
fun remindersFor(cards: List<Card>, today: LocalDate, told: Set<String>): List<Reminder> = cards.flatMap { card ->
    fun due(day: LocalDate?, mark: String, text: String): Reminder? {
        val left = ChronoUnit.DAYS.between(today, day ?: return null)
        if (left < 0) return null
        val step = REMIND_BEFORE.filter { left <= it }.minOrNull() ?: return null
        return Reminder(card, text, "$mark$step").takeIf { it.mark !in told }
    }
    listOfNotNull(due(card.lastDay, mark(card, card.expires), expiryText(card, today).orEmpty())) +
        card.coupons.mapNotNull { due(it.lastDay, mark(card, it.expires, it), couponText(it, today)) }
}
