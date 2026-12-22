package com.foodie.app.ui

import java.text.NumberFormat
import java.util.Locale

private fun grouped(n: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(n)

private fun num(s: String): Long = s.trim().toLongOrNull() ?: 0L

/** "1,200 pts · 300 to go", "1,500 pts · reward ready", "250 pts", or "" when there is nothing to show. */
fun pointsText(points: String, goal: String): String {
    val pts = num(points)
    val g = num(goal)
    return when {
        g > 0 && pts >= g -> "${grouped(pts)} pts · reward ready"
        g > 0 -> "${grouped(pts)} pts · ${grouped(g - pts)} to go"
        points.isNotBlank() -> "${grouped(pts)} pts"
        else -> ""
    }
}

/** 0..1 progress towards the goal, or 0 when no goal is set. */
fun progressFraction(points: String, goal: String): Float {
    val g = num(goal)
    if (g <= 0) return 0f
    return (num(points).toFloat() / g).coerceIn(0f, 1f)
}

/** Trims and prepends https:// unless the text already starts with http:// or https://. */
fun normalizeUrl(raw: String): String {
    val t = raw.trim()
    if (t.isEmpty()) return ""
    return if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(t)) t else "https://$t"
}
