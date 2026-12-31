package com.foodie.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun pointsAreEarnedSpentOrCounted() {
        assertEquals(1250L, newPoints("1200", "50", 0))
        assertEquals(50L, newPoints("", "50", 0))
        assertEquals(700L, newPoints("1200", "500", 1))
        assertEquals(0L, newPoints("100", "500", 1))
        assertEquals(80L, newPoints("1200", "80", 2))
        assertEquals(null, newPoints("1200", "", 0))
    }

    @Test fun pointsToGo() = assertEquals("1,200 pts · 300 to go", pointsText("1200", "1500"))
    @Test fun rewardReady() = assertEquals("1,500 pts · reward ready", pointsText("1500", "1500"))
    @Test fun rewardReadyOver() = assertEquals("2,000 pts · reward ready", pointsText("2000", "1500"))
    @Test fun plainPoints() = assertEquals("250 pts", pointsText("250", ""))
    @Test fun zeroPointsShown() = assertEquals("0 pts", pointsText("0", ""))
    @Test fun emptyWhenNoPoints() = assertEquals("", pointsText("", ""))
    @Test fun goalWithoutPoints() = assertEquals("0 pts · 500 to go", pointsText("", "500"))
    @Test fun progress() {
        assertEquals(0.8f, progressFraction("1200", "1500"), 0.001f)
        assertEquals(1f, progressFraction("2000", "1500"), 0f)
        assertEquals(0f, progressFraction("5", ""), 0f)
    }

    @Test fun prependsHttps() = assertEquals("https://example.com", normalizeUrl("example.com"))
    @Test fun keepsHttps() = assertEquals("https://example.com/a", normalizeUrl("https://example.com/a"))
    @Test fun keepsHttp() = assertEquals("http://example.com", normalizeUrl("http://example.com"))
    @Test fun trimsAndIgnoresCase() = assertEquals("HTTPS://X.com", normalizeUrl("  HTTPS://X.com "))
    @Test fun blankStaysBlank() = assertEquals("", normalizeUrl("  "))
}
