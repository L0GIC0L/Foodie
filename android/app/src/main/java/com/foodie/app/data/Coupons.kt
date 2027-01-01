package com.foodie.app.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Something a restaurant gives once, such as free fries, with the code to type in if there is one. */
@Serializable
data class Coupon(
    val what: String,
    val code: String = "",
    /** Its last day as 2027-01-31, or blank. */
    val expires: String = "",
)

val Coupon.lastDay: LocalDate? get() = dayOf(expires)

fun Coupon.isOver(today: LocalDate): Boolean = lastDay?.isBefore(today) ?: false

/** The coupon that ends next comes first, those without a day after them, and those that are over last. */
fun List<Coupon>.inOrder(today: LocalDate): List<Coupon> = sortedWith(compareBy({ it.isOver(today) }, { it.lastDay ?: LocalDate.MAX }, { it.what.lowercase() }))

/** "Ends in 5 days", or null without a last day. */
fun endText(coupon: Coupon, today: LocalDate): String? {
    val day = coupon.lastDay ?: return null
    return when (val left = ChronoUnit.DAYS.between(today, day)) {
        in Long.MIN_VALUE..-1 -> "Ended ${day.asText()}"
        0L -> "Ends today"
        1L -> "Ends tomorrow"
        in 2..30 -> "Ends in $left days"
        else -> "Ends ${day.asText()}"
    }
}

/** "Free fries: ends tomorrow". */
fun couponText(coupon: Coupon, today: LocalDate): String = listOfNotNull(coupon.what, endText(coupon, today)?.replaceFirstChar(Char::lowercase)).joinToString(": ")
