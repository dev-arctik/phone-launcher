<!--
README.md
Front page of the repo: what Simple Home is, what it looks like, why it is built this way, and how to build and install it.
-->

# Simple Home

A big-icon Android home screen for elderly and non-technical users. One scrolling page with a large clock, a search bar, and every app in big, high-contrast tiles: nothing to swipe between, nothing to configure, and nothing important to break by accident.

<p align="center">
  <img src="docs/images/home.png" alt="Home screen: large clock and date, search bar, Pinned, Recent and All apps" width="260">
  &nbsp;
  <img src="docs/images/options-card.png" alt="Long-press options card: Pin to top, Hide from home screen, App info, Cancel" width="260">
  &nbsp;
  <img src="docs/images/all-apps.png" alt="Bottom of the All apps grid with the Hidden apps button" width="260">
</p>

## Features

- **Clock and date** in a large block at the top that shrinks its text to fit instead of cutting it off. It follows the phone's 12/24-hour setting and language.
- **Search** that filters as you type and shows only the matching apps. Back clears it.
- **Pinned**: up to 8 favourite apps (two rows), in the order you pinned them.
- **Recent**: the last 8 apps opened from the home screen, newest first. Pinned and hidden apps are left out.
- **All apps A–Z** in a 4-column grid with large icons and bold names. Long names wrap between words, never in the middle of one.
- **Long-press any app** for a simple card: Pin to top, Hide from home screen, App info, Cancel.
- **Hidden apps** button at the bottom shows how many are hidden and lets you bring them back.
- **Safe with on-screen navigation buttons**: nothing is ever drawn under the Back / Home / Recents bar.
- **Home and Back always return to the top**, with the search cleared.
- Pinned, Recent and Hidden are saved on the phone. Uninstalled apps drop out of every section by themselves.
- Asks for **no permissions** and has no internet access.

## Design choices

**No direct Uninstall button.** A long-press is easy to trigger by accident, and an uninstall is hard to undo for someone who doesn't know how to reinstall an app. "App info" opens Android's own page, where Uninstall needs a second, deliberate tap plus Android's confirmation.

**Four apps per row.** That keeps icons around 72dp and names at 18sp or larger, which are easy to hit and read, while still showing a useful number of apps per screen. A name that is a single long word (like "Authenticator") shrinks slightly to fit instead of being split.

**No settings screen.** Every option is something the user could change by mistake and then not know how to change back. The defaults (black background, white bold text, a yellow accent) are chosen for readability, and the only adjustments are pin and hide, done with a long-press.

**One page, no drawers or widgets.** Everything is in a single vertical scroll, so there is no hidden second screen to get lost in.

## Build and install

Requirements (the versions this project is built with):

- JDK 17
- Android SDK with platform 37 (compileSdk and targetSdk 37). Point to it with `ANDROID_HOME` or `sdk.dir` in `local.properties`.
- The Gradle wrapper downloads Gradle 9.9.3 itself. Android Gradle Plugin 9.5.3, Kotlin 2.5.0.
- A phone or emulator running Android 8.0 (API 26) or newer, with USB debugging on.

Build the release APK and install it:

```bash
./gradlew assembleRelease
```

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

The release build is shrunk and optimised, and it is signed with your local debug key so it can be sideloaded straight away. It is not set up for the Play Store. `./gradlew assembleDebug` gives a debuggable build for development, but it uses noticeably more memory and scrolls less smoothly.

### Make it the default home screen

On the phone, open **Settings → Apps → Default apps → Home app** and pick **Simple Home**. The exact wording varies by phone maker; searching Settings for "Default apps" or "Home app" finds it. On many phones, pressing Home right after installing also asks which home app to use.

Or from a computer:

```bash
adb shell cmd package set-home-activity com.klutz.phonelauncher/.MainActivity
```

### Switch back

Pick the previous home app in the same Settings screen. Or find its name and set it with adb:

```bash
adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

```bash
adb shell cmd package set-home-activity <package>/<activity>
```

Uninstalling Simple Home (`adb uninstall com.klutz.phonelauncher`) also hands Home back to the phone's own launcher.

## Tech stack

Kotlin and Jetpack Compose, a single activity, minSdk 26. App data comes from Android's `LauncherApps` API; icons are loaded lazily at their drawn size and cached.

```
app/src/main/java/com/klutz/phonelauncher/
├── MainActivity.kt   single activity; Home and Back reset the screen
├── data/             installed apps (LauncherApps), icon cache, saved Pinned/Recent/Hidden lists
└── ui/               Compose UI: home grid and sections, clock, search, dialogs, theme
tests/manual/         manual test checklist used on a real phone
docs/images/          screenshots for this README
```

## License

MIT. See [LICENSE](LICENSE).
