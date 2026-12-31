package com.foodie.app.data

import android.content.Context
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val prettyJson = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = true
}

private val compactJson = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun encodeBackup(cards: List<Card>): String =
    prettyJson.encodeToString(Backup.serializer(), Backup(cards = cards))

/** Throws [IllegalArgumentException] when [json] is not a valid backup with a `cards` list. */
fun decodeBackup(json: String): List<Card> =
    try {
        repaired(prettyJson.decodeFromString(Backup.serializer(), json).cards)
    } catch (e: SerializationException) {
        throw IllegalArgumentException("Invalid backup: ${e.message}", e)
    }

/** Websites that were a preset once and are gone, with where they are now. */
private val moved = mapOf("https://app.starbucks.com" to "https://www.starbucks.com")

private fun repaired(cards: List<Card>): List<Card> = ensureUniqueIds(cards).map { it.copy(url = moved[it.url] ?: it.url) }

class CardStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("foodie", Context.MODE_PRIVATE)
    private val serializer = ListSerializer(Card.serializer())

    fun load(): List<Card> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            repaired(compactJson.decodeFromString(serializer, raw))
        } catch (e: SerializationException) {
            emptyList()
        }
    }

    fun save(cards: List<Card>) {
        prefs.edit().putString(KEY, compactJson.encodeToString(serializer, cards)).apply()
    }

    private companion object {
        const val KEY = "cards.v1"
    }
}
