package com.foodie.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Card(
    val id: String = "",
    val name: String,
    val url: String,
    val rewardsUrl: String = "",
    val warn: String = "",
    val member: String = "",
    val points: String = "",
    val goal: String = "",
    val notes: String = "",
    /** Favorites come first in the list. */
    val favorite: Boolean = false,
    /** Whether the member number is shown as a QR code instead of a barcode. */
    val qr: Boolean = false,
    /** The name of the [CodeType], or blank in cards from before there were more than two. */
    val code: String = "",
    /** The last day of the points as 2027-01-31, or blank. */
    val expires: String = "",
    val orders: List<Order> = emptyList(),
    val coupons: List<Coupon> = emptyList(),
)

/** Favorites first, then by name. */
fun inOrder(cards: List<Card>): List<Card> = cards.sortedWith(compareBy({ !it.favorite }, { it.name.lowercase() }))

@Serializable
data class Backup(
    val app: String = "foodie",
    val version: Int = 1,
    val cards: List<Card>,
)

data class Preset(val name: String, val url: String, val rewardsUrl: String, val warn: String)
