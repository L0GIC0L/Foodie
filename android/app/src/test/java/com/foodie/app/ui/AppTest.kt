package com.foodie.app.ui

import android.app.Application
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.foodie.app.data.AccentColor
import com.foodie.app.data.Corners
import com.foodie.app.data.PaletteStyle
import com.foodie.app.data.ThemeMode
import com.foodie.app.data.UiPrefs
import com.foodie.app.ui.adaptive.Fold
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/** The whole app on made-up restaurants. With -Proborazzi.test.record=true it leaves pictures in src/test/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var model: FoodieViewModel

    private fun newModel() = FoodieViewModel(compose.activity.application, SavedStateHandle())

    private fun open(prefs: UiPrefs = UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false), fold: Fold = Fold(), filled: Boolean = true) {
        model = newModel()
        if (filled) model.importJson(sampleBackup)
        model.changeLook { prefs }
        compose.setContent { FoodieApp(model, fold) }
        compose.waitForIdle()
    }

    private fun go(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun picture(name: String) = captureScreenRoboImage("src/test/screenshots/$name.png")

    private fun tour(name: String, prefs: UiPrefs) {
        open(prefs)
        picture("$name-list")
        go("Chipotle")
        picture("$name-detail")
        back()
        go("Settings")
        picture("$name-settings")
        go("Look")
        picture("$name-look")
    }

    @Test fun light() = tour("light", UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false))

    @Test fun dark() = tour("dark", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false))

    @Test fun ownColors() = tour("own", UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, accent = AccentColor.ORANGE))

    @Test fun another() = tour("another", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false, pureBlack = true, accent = AccentColor.TEAL, palette = PaletteStyle.PLAYFUL, corners = Corners.SHARP))

    @Test
    fun anEmptyListSaysWhatToDo() {
        open(filled = false)
        compose.onNodeWithText("No restaurants yet").assertIsDisplayed()
        picture("light-empty")
    }

    @Test
    fun aRestaurantIsFoundAndAdded() {
        open()
        compose.onNodeWithContentDescription("Add restaurant").performClick()
        compose.waitForIdle()
        picture("light-add")
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.onNodeWithText("Not on the list. Add it yourself with its website.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("subw")
        go("Subway")
        assertTrue(model.cards.value.any { it.name == "Subway" })
    }

    @Test
    fun yourOwnRestaurantNeedsANameAndAWebsite() {
        open()
        compose.onNodeWithContentDescription("Add restaurant").performClick()
        compose.waitForIdle()
        go("Add your own")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.onAllNodesWithText("Needed to save").assertCountEquals(2)
        compose.onNodeWithText("Name").performScrollTo().performTextInput("Corner Diner")
        compose.onNodeWithText("Ordering website").performScrollTo().performTextInput("example.com")
        picture("light-own-place")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("https://example.com", model.cards.value.single { it.name == "Corner Diner" }.url)
    }

    @Test
    fun theMemberCodeOpensFromTheListAsBarcodeOrQrCode() {
        open()
        compose.onNodeWithContentDescription("Member code of Dairy Queen").assertDoesNotExist()
        compose.onNodeWithContentDescription("Member code of Chipotle").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Barcode").assertIsDisplayed()
        val window = ShadowDialog.getLatestDialog().window!!
        assertEquals(1f, window.attributes.screenBrightness)
        assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
        picture("light-barcode")
        go("QR code")
        compose.onNodeWithContentDescription("QR code").assertIsDisplayed()
        picture("light-qr")
        go("Update points")
        compose.onNode(hasSetTextAction()).performTextInput("350")
        compose.onNodeWithText("1,550 pts · reward ready").assertIsDisplayed()
        picture("light-points")
        go("Save")
        // As after the app was closed.
        assertEquals("1550" to true, newModel().cards.value.single { it.name == "Chipotle" }.let { it.points to it.qr })
    }

    @Test
    fun favoritesComeFirst() {
        open()
        compose.onNodeWithContentDescription("More for Wendy's").performScrollTo().performClick()
        compose.waitForIdle()
        go("Add to favorites")
        assertEquals("Wendy's", model.cards.value.first().name)
        compose.onNodeWithContentDescription("Favorite").assertExists()
        picture("light-favorite")
    }

    @Test
    fun rewardsNeedAWebsite() {
        open()
        go("Panera Bread")
        compose.onNodeWithText("Rewards").assertIsNotEnabled()
    }

    @Test
    fun settingsChangeTheLookAndAreKept() {
        open()
        go("Settings")
        go("Look")
        compose.onNodeWithText("Dark").performScrollTo().performClick()
        compose.onNodeWithText("Sharp").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(ThemeMode.DARK, model.look.value.theme)
        assertEquals(Corners.SHARP, model.look.value.corners)
        // As after the app was closed.
        assertEquals(model.look.value, newModel().look.value)
    }

    @Test
    fun accentsWaitForDynamicColorToGoOff() {
        open(UiPrefs(theme = ThemeMode.LIGHT))
        go("Settings")
        go("Look")
        compose.onNodeWithContentDescription("Foodie").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Dynamic color").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Foodie").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccentColor.ORANGE, model.look.value.accent)
    }

    @Test
    fun theSearchFindsSettingsAndTheBackup() {
        open()
        go("Settings")
        go("Search settings")
        compose.onNode(hasSetTextAction()).performTextInput("restore")
        compose.onNodeWithText("Restore from file").assertIsDisplayed()
        picture("light-search")
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("reduce mot")
        compose.onNodeWithText("Reduce motion").performClick()
        compose.waitForIdle()
        assertTrue(model.look.value.reduceMotion)
    }

    @Test
    fun signingOutAsksFirst() {
        open()
        go("Settings")
        go("Backup and logins")
        picture("light-backup")
        go("Sign out of all restaurant sites")
        compose.onNodeWithText("Sign out everywhere?").assertIsDisplayed()
    }

    @Test
    fun resetKeepsTheRestaurants() {
        open()
        go("Settings")
        go("About and reset")
        go("Reset settings")
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        assertEquals(UiPrefs(), model.look.value)
        assertEquals(5, model.cards.value.size)
    }

    @Test
    fun backGoesThroughSettingsToTheRestaurants() {
        open()
        go("Settings")
        go("Motion")
        picture("light-motion")
        back()
        compose.onNodeWithText("Search settings").assertIsDisplayed()
        back()
        compose.onNodeWithText("Chipotle").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w841dp-h701dp-xhdpi")
    fun theListAndTheRestaurantShareAnOpenFoldable() {
        open()
        go("Chipotle")
        compose.onNodeWithText("Starbucks").assertIsDisplayed()
        compose.onNodeWithText("Order").assertIsDisplayed()
        picture("open-list")
    }

    @Test
    @Config(qualifiers = "w701dp-h841dp-xhdpi")
    fun settingsKeepClearOfAHingeAcross() {
        val hinge = Rect(0f, 831f, 1402f, 851f)
        open(fold = Fold(tabletop = true, hinge = hinge))
        go("Settings")
        go("Look")
        val rows = compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().maxOf { it.boundsInWindow.top }
        assertTrue("$rows", rows >= hinge.bottom)
        picture("tabletop-look")
    }
}
