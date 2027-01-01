# Foodie

One home-screen web app for all your restaurant rewards programs.

- **Order** opens the chain's own ordering website (sign in once there; you earn points normally).
- **Rewards** opens the chain's rewards page.
- **Code** shows your member number as a scannable barcode.
- Track points toward your next reward, plus notes.
- 50+ chains preset, or add any restaurant by URL.
- Data stays on your device. Back up / restore from the ⋯ menu.

## Run
Any static host works (e.g. GitHub Pages). Locally: `python3 -m http.server` then open http://localhost:8000.
On your phone, use “Add to Home Screen” to install it.

## Android app
A native Material 3 app for Pixel Fold and other phones (source in `android/`). Your restaurants are listed on one pane
and the selected restaurant's own website opens inside the app, side by side on the unfolded screen and one at a time
on the outer screen. Cards stay on the phone; back up and restore them as a JSON file from Settings → Backup and logins
(compatible with the web app's export). "Sign out of all restaurant sites" there clears the in-app browser's logins.

A member card can be scanned with the camera instead of typed. That uses the scanner of Google Play services, which reads the
card on the phone and gives Foodie the number only; Google may collect usage statistics about the scanner itself. The member
code opens straight from the list, as a barcode, a QR code or another type the card has, on a bright screen that stays on. Favorites come
first, and points can be updated as earned, spent or counted. "Orders" in a restaurant's menu keeps what you ordered and what it cost.
"Spending" above the list adds that up by month and restaurant.
The list can be sorted by name, closest reward or last order, and searched once it is long. Points can have a last day, and the
phone reminds you a week and a day before. "Coupons" keeps what a
restaurant gives you, with its code and its last day, and reminds you in the same way.
Once your last backup is a month old and something has changed, a note above the list offers a new one. Hold the app's icon, or use the
widget, to get to a member code at once. What is planned next is in [ROADMAP.md](ROADMAP.md).

Settings can be searched, and change how the app looks:

- **Look:** light, dark or pure black; colors from the wallpaper (Android 12 and later), Foodie's own orange, ten accents, or any
  hue of your own; four palettes, three levels of contrast and four corner sizes.
- **Motion:** springs that bounce or glide, their speed, and **Reduce motion**.

Install:
1. Download `foodie-(version).apk` from the [latest release](../../releases/latest) and open it on the phone.
2. Allow installs from that source when asked.
3. Tap "Install anyway" on the Play Protect warning.

Rebuild: `cd android && ./gradlew assembleDebug` (APK at `android/app/build/outputs/apk/debug/app-debug.apk`).

### Releasing

Raise `versionCode` and `versionName` in `android/app/build.gradle.kts` and write what is new to
`android/fastlane/metadata/android/en-US/changelogs/(versionCode).txt`. Once that is merged into `main`, the workflow Release
tests, builds, signs and publishes it. Changes that leave the version alone release nothing. The secret `RELEASE_KEY`
holds the signing key in Base64. Without it, or with another key than the latest release has, nothing is published.
