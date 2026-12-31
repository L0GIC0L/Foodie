package com.foodie.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.foodie.app.MainActivity
import com.foodie.app.R
import com.foodie.app.data.Card
import com.foodie.app.data.CardStore
import com.foodie.app.data.inOrder

/** The ways to a member code from outside the app: the shortcuts of its icon, and the widget. */
object Codes {
    /** The restaurants with a member number, favorites first. */
    fun of(cards: List<Card>): List<Card> = inOrder(cards).filter { it.member.isNotBlank() }

    /** Shows the member code of [card], or only opens the app. */
    fun open(context: Context, card: Card? = null): Intent = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // Android takes two intents that differ only in their extras for the same one.
        .apply { if (card != null) { data = Uri.fromParts("code", card.id, null); putExtra(MainActivity.CODE, card.id) } }

    /** Brings both up to date with [cards]. */
    suspend fun publish(context: Context, cards: List<Card>) {
        val room = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context).coerceAtMost(4)
        val shortcuts = of(cards).take(room).mapIndexed { i, card ->
            ShortcutInfoCompat.Builder(context, card.id).setShortLabel(card.name).setLongLabel("${card.name} member code")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_code)).setIntent(open(context, card)).setRank(i).build()
        }
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts) }
        val placed = AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, CodesWidgetReceiver::class.java))
        if (placed?.isNotEmpty() == true) runCatching { CodesWidget().updateAll(context) }
    }
}

/** The restaurants with a member number. A tap shows the code on a bright screen in the app, as a scanner needs it. */
class CodesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val cards = Codes.of(CardStore(context).load())
        provideContent { GlanceTheme { CodesWidgetContent(cards) } }
    }
}

@Composable
internal fun CodesWidgetContent(cards: List<Card>) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val base = GlanceModifier.fillMaxSize().appWidgetBackground().background(colors.widgetBackground).cornerRadius(28.dp)
    if (cards.isEmpty()) {
        Box(base.padding(16.dp).clickable(actionStartActivity(Codes.open(context))), contentAlignment = Alignment.Center) {
            Text("Add a member number to a restaurant to see its code here.", style = TextStyle(colors.onSurface, 14.sp))
        }
        return
    }
    LazyColumn(base.padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
        items(cards) { card ->
            Column {
                Row(
                    GlanceModifier.fillMaxWidth().height(48.dp).cornerRadius(20.dp).background(colors.primaryContainer).padding(horizontal = 14.dp)
                        .clickable(actionStartActivity(Codes.open(context, card))),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(ImageProvider(R.drawable.ic_code), null, GlanceModifier.size(22.dp), colorFilter = ColorFilter.tint(colors.onPrimaryContainer))
                    Spacer(GlanceModifier.width(12.dp))
                    Text(card.name, style = TextStyle(colors.onPrimaryContainer, 15.sp, FontWeight.Medium), maxLines = 1)
                }
                Spacer(GlanceModifier.height(6.dp))
            }
        }
    }
}

class CodesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CodesWidget()
}
