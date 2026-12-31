package com.foodie.app.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The days before the last one on which a reminder is due. */
val REMIND_BEFORE = listOf(7, 1)

private val short = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

fun LocalDate.asText(): String = format(short)

/** The last day of the points, or null if there is none. */
val Card.lastDay: LocalDate? get() = expires.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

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
fun runsOutSoon(card: Card, today: LocalDate): Boolean = card.lastDay?.let { ChronoUnit.DAYS.between(today, it) <= REMIND_BEFORE.max() } ?: false

/** A reminder that is due, and the mark that says it was given. */
data class Reminder(val card: Card, val mark: String)

/** The reminders that are due [today] and not yet in [told]. A phone that was off gives only the latest one it missed. */
fun remindersFor(cards: List<Card>, today: LocalDate, told: Set<String>): List<Reminder> = cards.mapNotNull { card ->
    val day = card.lastDay ?: return@mapNotNull null
    val left = ChronoUnit.DAYS.between(today, day)
    if (left < 0) return@mapNotNull null
    val step = REMIND_BEFORE.filter { left <= it }.minOrNull() ?: return@mapNotNull null
    Reminder(card, "${card.id}|$day|$step").takeIf { it.mark !in told }
}
