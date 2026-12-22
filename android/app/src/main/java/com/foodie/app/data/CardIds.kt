package com.foodie.app.data

private const val ID_CHARS = "abcdefghijklmnopqrstuvwxyz0123456789"

/** A random 8-character card id. */
fun randomCardId(): String = String(CharArray(8) { ID_CHARS.random() })

/**
 * Gives a fresh id to every card whose id is blank or already used by an earlier card, so ids are
 * non-blank and unique (the web app's `c.id || uid()`). Cards with good ids are returned unchanged.
 */
fun ensureUniqueIds(cards: List<Card>, newId: () -> String = ::randomCardId): List<Card> {
    val seen = HashSet<String>()
    cards.forEach { if (it.id.isNotBlank()) seen.add(it.id) }
    val used = HashSet<String>()
    return cards.map { c ->
        if (c.id.isNotBlank() && used.add(c.id)) {
            c
        } else {
            var id = newId()
            while (id.isBlank() || id in seen || id in used) id = newId()
            used.add(id)
            c.copy(id = id)
        }
    }
}
