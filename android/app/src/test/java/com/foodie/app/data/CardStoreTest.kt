package com.foodie.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CardStoreTest {
    @Test fun roundTrip() {
        val cards = listOf(
            Card("a1", "Arby's", "https://www.arbys.com", rewardsUrl = "https://x", member = "123", notes = "hi"),
            Card("b2", "Zaxby's", "https://www.zaxbys.com"),
        )
        assertEquals(cards, decodeBackup(encodeBackup(cards)))
    }

    @Test fun decodesWebShapeWithUnknownKey() {
        val json = """{"app":"foodie","version":1,"extra":true,"cards":[{"id":"x","name":"N","url":"u","future":1}]}"""
        assertEquals(listOf(Card("x", "N", "u")), decodeBackup(json))
    }

    @Test fun throwsOnMissingCards() {
        try { decodeBackup("{}"); fail() } catch (e: IllegalArgumentException) { }
    }

    @Test fun throwsOnGarbage() {
        try { decodeBackup("not json"); fail() } catch (e: IllegalArgumentException) { }
    }

    @Test fun presets() {
        assertEquals(52, PRESETS.size)
        val c = PRESETS.first { it.name == "Chick-fil-A" }
        assertEquals("https://www.chick-fil-a.com/order", c.url)
        assertTrue(PRESETS.all { it.name.isNotBlank() && it.url.startsWith("https://") })
    }
}
