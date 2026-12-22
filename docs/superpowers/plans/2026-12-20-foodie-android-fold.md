# Foodie Android (Pixel Fold, Material 3) — Implementation Plan

**Spec:** `docs/superpowers/specs/2026-12-20-rewards-hub-design.md`, amended by the user on 2026-12-20:
"build for Pixel Fold, Material 3. It just opens in Firefox. That's stupid. Everything in one app."
So: restaurant ordering/rewards sites must open **inside the app** (embedded WebView), never an external browser,
and the UI is native Material 3 that adapts to the Pixel Fold outer and inner screens.

**Goal:** Replace `android/` (Java WebView wrapper) with a Kotlin + Jetpack Compose Material 3 app.
List of the user's restaurants on one pane; the selected restaurant's own website runs in an in-app browser on the other
pane (side by side on the inner screen, one at a time with back navigation on the outer screen).

## Global Constraints (bind every task)

- Project root: `android/`. Package / applicationId: `com.foodie.app`. App name: `Foodie`.
- Toolchain (checked current stable 2026-12-20): AGP `9.5.3` (built-in Kotlin: do NOT apply `org.jetbrains.kotlin.android`),
  Kotlin compose plugin `org.jetbrains.kotlin.plugin.compose` `2.5.0`, kotlin serialization plugin `2.5.0`,
  Gradle wrapper `9.9.4`, compileSdk/targetSdk `36`, minSdk `26`, Java/JVM target 17.
- Libraries via `gradle/libs.versions.toml`: Compose BOM `2026.12.00`, `androidx.compose.material3:material3`,
  `androidx.compose.material3.adaptive:adaptive` / `adaptive-layout` / `adaptive-navigation` `1.3.0`,
  `androidx.compose.material3:material3-adaptive-navigation-suite` (version from BOM; else `1.5.0`),
  `androidx.activity:activity-compose` `1.13.1`, `androidx.core:core-ktx` `1.20.0`,
  `androidx.lifecycle:lifecycle-viewmodel-compose` `2.11.1`, `org.jetbrains.kotlinx:kotlinx-serialization-json` `1.13.0`,
  `junit:junit` `4.13.2` for JVM unit tests. No other libraries. No `androidx.window` (no tabletop needed).
- If a listed version fails to resolve or is incompatible, use the nearest stable version that builds and say so in the report.
- Android SDK at `/root/android-sdk` (`android/local.properties`: `sdk.dir=/root/android-sdk`, git-ignored).
- Material 3 theme with dynamic color on Android 12+ (fallback scheme seeded from brand orange `#D9480F`), light + dark.
- Manifest: no `screenOrientation`, `resizeableActivity` default. Ruling: activity declares
  `android:configChanges="orientation|screenSize|smallestScreenSize|screenLayout|density|keyboardHidden"` so folding
  never reloads a restaurant page mid-checkout; Compose still re-reads window size class.
- Permissions: `INTERNET` only.
- Web app files at repo root (`index.html`, etc.) stay as they are; the Android app no longer bundles them.
- Build check for every task: `cd android && ./gradlew assembleDebug testDebugUnitTest` passes.
- Commit on the current branch with a clear message; never push.

## Data model (shared contract)

```kotlin
@Serializable data class Card(
  val id: String, val name: String, val url: String, val rewardsUrl: String = "",
  val warn: String = "", val member: String = "", val points: String = "", val goal: String = "", val notes: String = "")
@Serializable data class Backup(val app: String = "foodie", val version: Int = 1, val cards: List<Card>)
data class Preset(val name: String, val url: String, val rewardsUrl: String, val warn: String)
```
Backup JSON must stay compatible with the web app's export (`{"app":"foodie","version":1,"cards":[...]}`; unknown keys ignored).

---

### Task 1: Compose project skeleton

Delete the old Java wrapper sources (`android/app/src/main/java/com/foodie/app/MainActivity.java`, Groovy build files)
and create a Kotlin DSL project: `android/settings.gradle.kts`, `android/build.gradle.kts`, `android/gradle.properties`
(`android.useAndroidX=true`), `android/gradle/libs.versions.toml`, Gradle wrapper 9.9.4 (`gradle wrapper --gradle-version 9.9.4`
using `/opt/gradle/bin/gradle` if needed; commit `gradlew`, `gradlew.bat`, `gradle/wrapper/*`), `android/app/build.gradle.kts`,
manifest per Global Constraints, `ui/theme/Theme.kt` (`FoodieTheme`), `MainActivity.kt` (edge-to-edge, `FoodieTheme { FoodieApp() }`),
`ui/FoodieApp.kt` with a `NavigationSuiteScaffold` holding two destinations — "Restaurants" (icon: Restaurant / Storefront) and
"Backup" (icon: Settings) — each showing placeholder text for now. Keep the existing launcher icon resources
(`res/drawable/ic_fg.xml`, `res/mipmap-anydpi-v26/ic_launcher.xml`, `res/values/colors.xml`).
Add one trivial JVM unit test so `testDebugUnitTest` runs. Verify the build command passes.

### Task 2: Data layer + Code 128

Files under `com.foodie.app.data`:
- `Model.kt`: the shared contract above.
- `Presets.kt`: `val PRESETS: List<Preset>` — copy all 52 entries **exactly** (name, url, rewardsUrl, warn) from the
  `PRESETS` array in repo-root `index.html`, same order.
- `CardStore.kt`: pure functions `encodeBackup(cards): String` (pretty JSON) and `decodeBackup(json): List<Card>`
  (`ignoreUnknownKeys = true`, throws `IllegalArgumentException` on invalid/no `cards`), plus class `CardStore(context)`
  persisting `List<Card>` as JSON in SharedPreferences `foodie` key `cards.v1`.
- `Code128.kt`: `object Code128 { fun encode(text: String): List<Int>? }` returning module widths (bar,space,bar,…) for
  Code 128 set B including start (104), checksum and stop `2331112`; null when any char is outside ASCII 32..126.
  Use the 106-entry width table from `index.html` (`C128`). Checksum = (104 + Σ i·value_i) mod 103, i from 1.
- `ui/FoodieViewModel.kt` (`AndroidViewModel`): `StateFlow<List<Card>>` sorted by name (case-insensitive), `selectedId`
  held in `SavedStateHandle`, functions `addPreset(Preset)`, `addCustom(...)`/`save(card)`, `remove(id)`, `select(id?)`,
  `exportJson(): String`, `importJson(json)` (replace all). New ids: random 8-char alphanumeric.
JVM unit tests: Code128 for `"HZ12345678"` — total modules = 11·(len+3)+2, starts with `[2,1,1,2,1,4]`, ends with
`[2,3,3,1,1,1,2]`, checksum value correct (compute independently in the test); null for `"é"`;
backup round-trip; decode of web-app-shaped JSON with an extra unknown key; decode throws on `{}`; `PRESETS.size == 52`
and contains `"Chick-fil-A"` with url `https://www.chick-fil-a.com/order`.

### Task 3: Adaptive list-detail UI with in-app browser

Restaurants destination uses `NavigableListDetailPaneScaffold` + `rememberListDetailPaneScaffoldNavigator<String>()`
(content key = card id), selection mirrored into the ViewModel so it survives recreation.
- **List pane:** top app bar "Foodie" with an Add action; Material 3 `ElevatedCard` per restaurant: name, points text
  (`"1,200 pts · 300 to go"`, `"… · reward ready"`, or just pts), `LinearProgressIndicator` when goal set, `warn` text in
  `colorScheme.error`, notes in `onSurfaceVariant`. Tap card → open detail on its ordering site. Empty state with an Add button.
- **Add:** full-screen dialog or modal bottom sheet with a search field filtering PRESETS (already-added ones disabled
  and labelled "Added") plus "Add your own" → edit sheet.
- **Edit sheet** (`ModalBottomSheet`): fields name, ordering URL, rewards URL, member number, points, next reward at
  (number keyboards), notes; Save / Remove (Remove asks to confirm). Name and ordering URL required; URLs must start
  with http(s) (prepend `https://` if no scheme).
- **Detail pane (in-app browser):** top bar with back (navigator back on single pane), restaurant name, segmented
  buttons "Order" / "Rewards" (Rewards disabled when no rewardsUrl), actions: Reload, Member code (disabled without member),
  Edit. Below it a thin progress bar while loading and the `WebView` (`AndroidView`).
  WebView rules: JavaScript + DOM storage on; `CookieManager` accepts cookies and third-party cookies, `flush()` on pause;
  all http(s) navigation, including `target=_blank`/`window.open` (`setSupportMultipleWindows(false)`), stays in the WebView;
  non-http schemes (`tel:`, `mailto:`, `intent:`, `market:` …) go to `Intent.ACTION_VIEW` with a Toast on failure; file
  upload via `onShowFileChooser` using an activity-result launcher; system back goes back in WebView history before
  closing the pane. Remember one WebView per open card id so switching restaurants and folding keeps pages alive.
- **Member code:** dialog on white background drawing `Code128.encode(member)` on a `Canvas` (quiet zone 10 modules,
  crisp black bars), the number in monospace under it, and the note about rotating codes from `index.html`.
Add `@PreviewScreenSizes` on the list pane composable.

### Task 4: Backup screen + final APK

Backup destination: explanation text (cards live only on this phone; logins live in the in-app browser), buttons
"Back up to file" (`ActivityResultContracts.CreateDocument("application/json")`, default name `foodie-backup-YYYY-MM-DD.json`)
and "Restore from file" (`OpenDocument`, confirm dialog "Replace N cards with M from backup?"), Snackbar results,
and a "Sign out of all restaurant sites" button that clears `CookieManager` cookies and WebStorage after confirming.
Then build `./gradlew assembleDebug` and copy the APK to `android/foodie.apk` (git-ignored). Update `README.md` Android
section: what the app does, install steps, rebuild command.
