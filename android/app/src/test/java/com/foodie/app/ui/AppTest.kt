package com.foodie.app.ui

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ClipboardManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.work.Configuration
import androidx.work.WorkManager
import com.foodie.app.data.AccentColor
import com.foodie.app.data.CardSort
import com.foodie.app.data.CodeType
import com.foodie.app.data.Corners
import com.foodie.app.data.Order
import com.foodie.app.data.PRESETS
import com.foodie.app.data.withOrder
import com.foodie.app.data.PaletteStyle
import com.foodie.app.data.ThemeMode
import com.foodie.app.data.UiPrefs
import com.foodie.app.data.codeType
import com.foodie.app.data.Coupon
import com.foodie.app.data.asText
import com.foodie.app.reminders.ExpiryReminder
import com.foodie.app.ui.adaptive.Fold
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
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
    private var scanner = CardScanner { _, _, onFailed -> onFailed() }

    private fun newModel() = FoodieViewModel(compose.activity.application, SavedStateHandle())

    private fun open(prefs: UiPrefs = UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false), fold: Fold = Fold(), filled: Boolean = true) {
        model = newModel()
        if (filled) model.importJson(sampleBackup)
        model.changeLook { prefs }
        compose.setContent { CompositionLocalProvider(LocalCardScanner provides scanner) { FoodieApp(model, fold) } }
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
    fun pointsGetALastDayAndAReminder() {
        val app = compose.activity.application
        if (!WorkManager.isInitialized()) WorkManager.initialize(app, Configuration.Builder().build())
        open()
        val today = LocalDate.now()
        val card = model.cards.value.first { it.name == "Chipotle" }
        compose.runOnUiThread { model.change(card.id) { copy(expires = today.plusDays(1).toString()) } }
        compose.waitForIdle()
        compose.onNodeWithText("Points run out tomorrow").assertIsDisplayed()
        assertEquals(1, WorkManager.getInstance(app).getWorkInfosForUniqueWork("expiry").get().count { !it.state.isFinished })
        picture("light-expiry")

        val phone = shadowOf(app.getSystemService(NotificationManager::class.java))
        ExpiryReminder.remind(app, today)
        assertEquals(0, phone.size())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ExpiryReminder.remind(app, today)
        assertEquals("Points run out tomorrow", phone.allNotifications.single().extras.getString(Notification.EXTRA_TEXT))
        app.getSystemService(NotificationManager::class.java).cancelAll()
        ExpiryReminder.remind(app, today)
        assertEquals(0, phone.size())

        compose.onNodeWithContentDescription("More for Chipotle").performClick()
        go("Edit")
        compose.onNodeWithContentDescription("Points do not run out").performScrollTo()
        picture("light-expiry-edit")
        compose.onNodeWithContentDescription("Points do not run out").performClick()
        compose.onNodeWithText("Points run out on…").performScrollTo().performClick()
        compose.waitForIdle()
        picture("light-expiry-pick")
        go("Cancel")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("", model.cards.value.first { it.id == card.id }.expires)
        assertEquals(0, WorkManager.getInstance(app).getWorkInfosForUniqueWork("expiry").get().count { !it.state.isFinished })
    }

    @Test
    fun aCouponIsAddedRemindedOfAndUsed() {
        val app = compose.activity.application
        if (!WorkManager.isInitialized()) WorkManager.initialize(app, Configuration.Builder().build())
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        open()
        val today = LocalDate.now()
        val id = model.cards.value.first { it.name == "Wendy's" }.id
        fun coupons() = model.cards.value.first { it.id == id }.coupons
        compose.runOnUiThread { model.change(id) { copy(coupons = listOf(Coupon("Free fries", "FRY5", today.plusDays(1).toString()))) } }
        compose.waitForIdle()
        compose.onNodeWithText("Free fries: ends tomorrow").assertExists()
        picture("light-coupon-list")
        ExpiryReminder.remind(app, today)
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertEquals("Wendy's", shown.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Free fries: ends tomorrow", shown.extras.getString(Notification.EXTRA_TEXT))

        compose.onNodeWithContentDescription("More for Wendy's").performScrollTo().performClick()
        go("Coupons")
        compose.onNodeWithText("What you get").performScrollTo().performTextInput("Free drink with a burger")
        compose.onNodeWithText("Add coupon").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(listOf("Free fries", "Free drink with a burger"), coupons().map { it.what })
        picture("light-coupons")
        compose.onNodeWithContentDescription("Copy the code of Free fries").performClick()
        compose.waitForIdle()
        assertEquals("FRY5", app.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString())
        compose.onNodeWithContentDescription("Used Free fries").performClick()
        compose.waitForIdle()
        assertEquals(listOf("Free drink with a burger"), coupons().map { it.what })
        // In the sheet and, behind it, in the list.
        compose.onAllNodesWithText("Free drink with a burger").assertCountEquals(2)
        assertEquals(0, WorkManager.getInstance(app).getWorkInfosForUniqueWork("expiry").get().count { !it.state.isFinished })
    }

    @Test
    fun anOldBackupIsNotedOnceSomethingHasChanged() {
        open()
        val note = "Your last backup was 42 days ago, and your restaurants have changed since."
        val day = LocalDate.now().minusDays(42)
        compose.runOnUiThread { model.backedUp(model.cards.value, day) }
        compose.waitForIdle()
        compose.onNodeWithText(note).assertDoesNotExist()
        compose.runOnUiThread { model.change(model.cards.value.first().id) { copy(points = "1300") } }
        compose.waitForIdle()
        compose.onNodeWithText(note).assertIsDisplayed()
        picture("light-backup-note")
        assertEquals(model.backupLog.value, newModel().backupLog.value)
        go("Later")
        compose.onNodeWithText(note).assertDoesNotExist()
        go("Settings")
        go("Backup and logins")
        compose.onNodeWithText("Last backup: ${day.asText()}.", substring = true).assertIsDisplayed()
    }

    @Test
    fun aShortcutShowsTheMemberCodeFromAnywhere() {
        open()
        go("Settings")
        compose.runOnUiThread { model.askCode(model.cards.value.first { it.name == "Chipotle" }.id) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Barcode").assertIsDisplayed()
        go("Close")
        compose.onNodeWithContentDescription("Barcode").assertDoesNotExist()
        assertEquals(null, model.askedCode.value)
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
    fun aScannedCardKeepsItsNumberAndItsType() {
        var works = false
        scanner = CardScanner { _, onFound, onFailed -> if (works) onFound("4006381333931", CodeType.EAN_13) else onFailed() }
        open()
        compose.onNodeWithContentDescription("More for Dairy Queen").performScrollTo().performClick()
        go("Edit")
        compose.onNodeWithContentDescription("Scan the member card").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("The scanner did not start", substring = true).assertExists()
        works = true
        compose.onNodeWithContentDescription("Scan the member card").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("The scanner did not start", substring = true).assertDoesNotExist()
        compose.onNodeWithText("4006381333931").assertExists()
        picture("light-scanned")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Member code of Dairy Queen").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("EAN-13").assertIsDisplayed()
        picture("light-ean")
        // The third choice opens the other types.
        go("EAN-13")
        go("PDF417")
        compose.onNodeWithContentDescription("PDF417").assertIsDisplayed()
        picture("light-pdf417")
        assertEquals(CodeType.PDF_417, newModel().cards.value.single { it.name == "Dairy Queen" }.codeType)
        go("PDF417")
        go("UPC-E")
        compose.onNodeWithText("This number does not fit UPC-E", substring = true).assertExists()
    }

    @Test
    fun aCardScannedForANewRestaurantKeepsItsType() {
        scanner = CardScanner { _, onFound, _ -> onFound("12345678", CodeType.ITF) }
        open()
        compose.onNodeWithContentDescription("Add restaurant").performClick()
        compose.waitForIdle()
        go("Add your own")
        compose.onNodeWithText("Name").performTextInput("Corner Diner")
        compose.onNodeWithText("Ordering website").performTextInput("diner.example")
        compose.onNodeWithContentDescription("Scan the member card").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("12345678" to CodeType.ITF, newModel().cards.value.single { it.name == "Corner Diner" }.let { it.member to it.codeType })
    }

    @Test
    fun ordersAreKeptAndRepeated() {
        open()
        compose.onNodeWithContentDescription("More for Panera Bread").performClick()
        go("Orders")
        compose.onNodeWithText("What you ordered").performTextInput("Soup and bread")
        compose.onNodeWithText("Price (optional)").performTextInput("12.x")
        compose.onNodeWithText("Add").assertIsNotEnabled()
        compose.onNodeWithText("12.x").performTextReplacement("12.50")
        go("Add")
        compose.onNodeWithContentDescription("Ordered Soup and bread again today").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("$25.00 this month · $25.00 in all").assertExists()
        picture("light-orders")
        assertEquals(listOf(1250L, 1250L), newModel().cards.value.single { it.name == "Panera Bread" }.orders.map { it.cents })
        compose.onAllNodesWithContentDescription("Remove Soup and bread").onFirst().performClick()
        compose.waitForIdle()
        assertEquals(1, model.cards.value.single { it.name == "Panera Bread" }.orders.size)
    }

    @Test
    fun spendingShowsEachMonth() {
        open()
        compose.onNodeWithContentDescription("Spending").assertDoesNotExist()
        val prices = mapOf("Panera Bread" to listOf(1250L, 980L, 1435L), "Starbucks" to listOf(645L, 645L), "Wendy's" to listOf(890L))
        val now = LocalDate.now().withDayOfMonth(1)
        compose.runOnUiThread {
            for (card in model.cards.value) prices[card.name]?.forEachIndexed { i, cents -> model.change(card.id) { withOrder(Order(now.minusMonths(i.toLong()).toString(), "x", cents)) } }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Spending").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("$27.85").assertExists()
        compose.onNodeWithText("Wendy's · $8.90").assertExists()
        compose.onNodeWithText("$16.25").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Panera Bread · $9.80").assertExists()
        picture("light-spending")
    }

    @Test
    fun aLongListIsSearchedAndSorted() {
        open()
        compose.onNodeWithText("Search restaurants").assertDoesNotExist()
        compose.runOnUiThread { for (p in PRESETS.filter { p -> model.cards.value.none { it.name == p.name } }.take(4)) model.addPreset(p) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sort by Name").performClick()
        go("Closest reward")
        picture("light-sorted")
        fun top(name: String) = compose.onNodeWithText(name).fetchSemanticsNode().boundsInRoot.top
        assertTrue(top("Starbucks") < top("Chipotle"))
        assertEquals(CardSort.REWARD, newModel().sort.value)
        compose.onNodeWithText("Search restaurants").performTextInput("guac")
        compose.waitForIdle()
        compose.onNodeWithText("Chipotle").assertExists()
        compose.onNodeWithText("Starbucks").assertDoesNotExist()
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
