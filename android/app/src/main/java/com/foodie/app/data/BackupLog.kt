package com.foodie.app.data

import android.content.SharedPreferences
import androidx.core.content.edit
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** From this many days on a backup is old. */
private const val OLD = 30L

/** When the restaurants were last backed up, to tell when it is time again. */
data class BackupLog(
    /** The day of the last backup or, as long as there is none, the day from which one is missing. */
    val day: LocalDate,
    /** What was in the last backup, as [contentOf] it; null as long as there is none. */
    val content: Int? = null,
    /** The day until which the note stays away after "Later". */
    val quietUntil: LocalDate? = null,
) {
    fun isDue(cards: List<Card>, today: LocalDate): Boolean = cards.isNotEmpty() && contentOf(cards) != content &&
        ChronoUnit.DAYS.between(day, today) >= OLD && (quietUntil == null || !today.isBefore(quietUntil))

    fun later(today: LocalDate): BackupLog = copy(quietUntil = today.plusDays(OLD))

    companion object {
        fun contentOf(cards: List<Card>): Int = cards.sortedBy { it.id }.hashCode()
    }
}

/** "Your last backup was 42 days ago, and …". */
fun backupText(log: BackupLog, today: LocalDate): String =
    if (log.content == null) "Your restaurants are only on this phone. A backup file keeps a copy."
    else "Your last backup was ${ChronoUnit.DAYS.between(log.day, today)} days ago, and your restaurants have changed since."

class BackupLogStore(private val prefs: SharedPreferences) {
    /** What was noted last. The first time the days are counted from [today] on. */
    fun load(today: LocalDate): BackupLog {
        val day = dayOf(prefs.getString("day", null).orEmpty()) ?: return BackupLog(today).also(::save)
        return BackupLog(day, if ("content" in prefs) prefs.getInt("content", 0) else null, dayOf(prefs.getString("quiet", null).orEmpty()))
    }

    fun save(log: BackupLog) = prefs.edit {
        putString("day", log.day.toString())
        if (log.content == null) remove("content") else putInt("content", log.content)
        putString("quiet", log.quietUntil?.toString())
    }
}
