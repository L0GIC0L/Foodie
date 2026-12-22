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
)

@Serializable
data class Backup(
    val app: String = "foodie",
    val version: Int = 1,
    val cards: List<Card>,
)

data class Preset(val name: String, val url: String, val rewardsUrl: String, val warn: String)
