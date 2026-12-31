package com.foodie.app.widget

import android.app.Application
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.glance.appwidget.testing.unit.hasStartActivityClickAction
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.glance.testing.unit.hasTextEqualTo
import androidx.test.core.app.ApplicationProvider
import com.foodie.app.MainActivity
import com.foodie.app.data.Card
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CodesWidgetTest {
    private val context: Application get() = ApplicationProvider.getApplicationContext()
    private fun card(name: String, member: String = "1", favorite: Boolean = false) = Card(name.lowercase(), name, "https://example.com", member = member, favorite = favorite)
    private val cards = listOf(card("Apple"), card("Bread", member = ""), card("Cake", favorite = true))

    @Test fun onlyRestaurantsWithANumberAreThereFavoritesFirst() = assertEquals(listOf("Cake", "Apple"), Codes.of(cards).map { it.name })

    @Test fun theIconHasTheFirstFourAsShortcuts() = runBlocking {
        Codes.publish(context, cards + listOf(card("Dates"), card("Eggs"), card("Figs")))
        val shortcuts = ShortcutManagerCompat.getDynamicShortcuts(context).sortedBy { it.rank }
        assertEquals(listOf("Cake", "Apple", "Dates", "Eggs"), shortcuts.map { it.shortLabel.toString() })
        assertEquals("cake", shortcuts.first().intent.getStringExtra(MainActivity.CODE))
        Codes.publish(context, emptyList())
        assertEquals(0, ShortcutManagerCompat.getDynamicShortcuts(context).size)
    }

    @Test fun aTapAsksForThatCode() = runGlanceAppWidgetUnitTest {
        setContext(context)
        setAppWidgetSize(DpSize(160.dp, 160.dp))
        provideComposable { CodesWidgetContent(Codes.of(cards)) }
        onNode(hasTextEqualTo("Cake")).assertExists()
        onAllNodes(hasTextEqualTo("Bread")).assertCountEquals(0)
        onNode(hasStartActivityClickAction(Codes.open(context, cards.last()))).assertExists()
        assertFalse(Codes.open(context, cards[0]).filterEquals(Codes.open(context, cards[2])))
    }

    @Test fun withoutNumbersItSaysWhatToDo() = runGlanceAppWidgetUnitTest {
        setContext(context)
        provideComposable { CodesWidgetContent(emptyList()) }
        onNode(hasText("Add a member number")).assertExists()
    }
}
