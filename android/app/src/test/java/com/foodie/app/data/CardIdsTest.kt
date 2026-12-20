package com.foodie.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardIdsTest {
    private fun seq(vararg ids: String): () -> String { val it = ids.iterator(); return { it.next() } }

    @Test fun keepsUniqueIds() {
        val cards = listOf(Card("a", "A", "u"), Card("b", "B", "u"))
        assertEquals(cards, ensureUniqueIds(cards, seq()))
    }

    @Test fun replacesBlankIds() {
        val out = ensureUniqueIds(listOf(Card("", "A", "u"), Card("  ", "B", "u")), seq("n1", "n2"))
        assertEquals(listOf("n1", "n2"), out.map { it.id })
    }

    @Test fun replacesDuplicateKeepingFirst() {
        val out = ensureUniqueIds(listOf(Card("a", "A", "u"), Card("a", "B", "u"), Card("a", "C", "u")), seq("n1", "n2"))
        assertEquals(listOf("a", "n1", "n2"), out.map { it.id })
        assertEquals(listOf("A", "B", "C"), out.map { it.name })
    }

    @Test fun generatedIdNeverCollidesWithLaterExistingId() {
        val out = ensureUniqueIds(listOf(Card("", "A", "u"), Card("x", "B", "u")), seq("x", "y"))
        assertEquals(listOf("y", "x"), out.map { it.id })
    }

    @Test fun generatedIdsAreEightCharsAndUnique() {
        val out = ensureUniqueIds(List(50) { Card("", "N$it", "u") })
        assertEquals(50, out.map { it.id }.toSet().size)
        assertTrue(out.all { it.id.length == 8 })
    }

    @Test fun backupWithoutIdsLoadsAndGetsIds() {
        val cards = decodeBackup("""{"cards":[{"name":"A","url":"u"},{"name":"B","url":"u"},{"id":"k","name":"C","url":"u"},{"id":"k","name":"D","url":"u"}]}""")
        assertEquals(4, cards.map { it.id }.toSet().size)
        assertTrue(cards.all { it.id.isNotBlank() })
        assertEquals("k", cards[2].id)
    }
}
