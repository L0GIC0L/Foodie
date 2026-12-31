package com.foodie.app.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.foodie.app.MainActivity
import com.foodie.app.R
import com.foodie.app.data.Card
import com.foodie.app.data.CardStore
import com.foodie.app.data.expiryText
import com.foodie.app.data.remindersFor
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Looks once a day for points that are about to run out. */
class ExpiryReminder(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        remind(applicationContext, LocalDate.now())
        return Result.success()
    }

    companion object {
        private const val NAME = "expiry"
        private const val TOLD = "told"
        private const val CHANNEL = "expiry"
        private const val ID = 1
        private val TIME = LocalTime.of(10, 0)

        /** Starts the daily look if one of [cards] has a last day, or ends it. */
        fun set(context: Context, cards: List<Card>) {
            val work = WorkManager.getInstance(context)
            if (cards.none { it.expires.isNotBlank() }) {
                work.cancelUniqueWork(NAME)
                return
            }
            val now = LocalDateTime.now()
            val next = now.with(TIME).let { if (it.isAfter(now)) it else it.plusDays(1) }
            val request = PeriodicWorkRequestBuilder<ExpiryReminder>(1, TimeUnit.DAYS).setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES).build()
            work.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun allowed(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        @SuppressLint("MissingPermission") // Lint does not see that allowed looks.
        internal fun remind(context: Context, today: LocalDate) {
            val phone = NotificationManagerCompat.from(context)
            if (!allowed(context) || !phone.areNotificationsEnabled()) return
            val prefs = context.getSharedPreferences("reminders", Context.MODE_PRIVATE)
            val told = prefs.getStringSet(TOLD, emptySet()).orEmpty()
            val cards = CardStore(context).load()
            val due = remindersFor(cards, today, told)
            if (due.isEmpty()) return
            // Marks of cards that are gone, or that have another day now, are dropped.
            val live = cards.map { "${it.id}|${it.expires}|" }
            prefs.edit { putStringSet(TOLD, (told + due.map { it.mark }).filter { mark -> live.any(mark::startsWith) }.toSet()) }

            phone.createNotificationChannel(
                NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName("Points that run out").setDescription("A week before and the day before").build(),
            )
            val lines = due.map { "${it.card.name}: ${expiryText(it.card, today)?.replaceFirstChar(Char::lowercase)}" }
            val one = due.singleOrNull()?.card
            val open = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_redeem)
                .setContentTitle(one?.name ?: "Points are running out")
                .setContentText(if (one != null) expiryText(one, today) else lines.joinToString(", "))
                .apply { if (one == null) setStyle(NotificationCompat.InboxStyle().also { style -> lines.forEach(style::addLine) }) }
                .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build()
            phone.notify(ID, notification)
        }
    }
}
