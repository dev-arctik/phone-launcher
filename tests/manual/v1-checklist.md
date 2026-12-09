<!--
tests/manual/v1-checklist.md
Manual test checklist for launcher v1, run by the Tester session on the Redmi Note 10 Pro (adb serial bf6bf2d3).
Covers layout, search, launching, Pinned/Recent sections, the long-press options card, hide/un-hide persistence, and install/uninstall while open.
-->

# Launcher v1: manual test checklist

## Ground rules
- Device: always `adb -s bf6bf2d3`. Never touch `emulator-5554`.
- Take a screenshot before every tap or swipe. Do one step at a time, with no tapping scripts.
- Don't set the launcher as the default home app or change phone settings. Open it with `adb -s bf6bf2d3 shell am start -n <pkg>/<activity>`.
- Save screenshots in `playwright-screenshots/` and give each one a clear name.
- For each check, record a pass or fail. Any failure gets repro steps and a screenshot.

## 1. Layout and readability (1080×2400)
- [ ] The launcher opens without crashing and the first screen draws in under about 2 seconds.
- [ ] The time and date block is at the top and is about the size of 4×2 icons. Both are readable at arm's length.
- [ ] The time is correct and updates within a minute. The date matches the phone's date.
- [ ] The search bar sits right below the clock and is easy to see and tap.
- [ ] Below the search bar come "Pinned", then "Recent", then "All apps" (A–Z, 4 per row). An empty Pinned or Recent section doesn't show at all, not even its heading.
- [ ] The app grid shows huge icons and big names. Long names wrap or shorten neatly, with no overlap or clipping.
- [ ] Every launchable app appears in A–Z order, and upper/lower case doesn't change the order. Compare against `adb -s bf6bf2d3 shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.LAUNCHER`.
- [ ] The launcher doesn't list itself, unless that was intended.
- [ ] The page scrolls smoothly as one vertical scroll from the clock to the last app. The status bar and nav bar cover no content.
- [ ] Text and icons have good contrast. With the phone's font size and display size raised, the layout still works and nothing is cut off.

## 2. Search
- [ ] Tapping the search bar brings up the keyboard, and the keyboard doesn't hide the results.
- [ ] Partial matches work: `wha` finds WhatsApp, and a letter in the middle of a name matches if that's the intended rule.
- [ ] Search ignores case: `WHA` and `wha` give the same results.
- [ ] A search with no matches shows a clear "No apps found" message, not a blank screen.
- [ ] Clearing the search (with the X button or by deleting text) brings back the full list.
- [ ] Back or a tap outside the search bar closes the keyboard without leaving the launcher.
- [ ] Hidden apps stay out of search results, unless the design says otherwise.
- [ ] While there's text in the search bar, only matches show: no section headings, and an app that's pinned or recent appears once, not twice.
- [ ] A search of only spaces behaves like an empty search.

## 3. Launching apps
- [ ] Tapping an icon opens the right app. Check at least 5 apps, including the first and last in the list.
- [ ] Tapping the name opens the app too, not only the icon.
- [ ] Pressing Back from the opened app returns to the launcher, with the scroll position and search in a sensible state.
- [ ] Fast double taps don't open the app twice or crash the launcher.
- [ ] The launcher handles an app that can't be launched without crashing.

## 4. Long-press options card
- [ ] A long-press opens a card with the app's icon and name, plus "Pin to top" (or "Unpin"), "Hide from home screen", and "Cancel". The buttons are big and easy to read.
- [ ] A short tap opens the app and doesn't open the card.
- [ ] "Cancel", Back, and a tap outside the card all close it and change nothing.

## 5. Pinned
- [ ] "Pin to top" adds the app to Pinned right away, in the order apps were pinned. The app still shows in All apps too.
- [ ] A long-press on a pinned app (in Pinned or in All apps) shows "Unpin", and that removes it from Pinned.
- [ ] Unpinning the last app removes the Pinned heading.

## 6. Recent
- [ ] Opening an app from the launcher puts it first in Recent, newest first, with at most 4 apps.
- [ ] Opening the same app again moves it to the front and doesn't add a duplicate.
- [ ] Pinned apps never show in Recent. If a recent app gets pinned, the next older one fills its place.
- [ ] Apps opened from somewhere else (not the launcher) don't show in Recent.

## 7. Hide and un-hide
- [ ] After "Hide from home screen", the app leaves All apps, Pinned and Recent right away, and the A–Z order stays correct.
- [ ] Hiding a pinned app also unpins it, so un-hiding it doesn't bring it back as pinned.
- [ ] A "Hidden apps (N)" button appears at the bottom with the right count, and it opens a list of hidden apps with "Show" buttons.
- [ ] "Show" puts the app back in its correct A–Z position. Once the last app is shown, the list closes and the button disappears.

## 8. Surviving a restart
- [ ] Pin 1 app, hide 1 app, and open 2 apps. Then run `adb -s bf6bf2d3 shell am force-stop com.klutz.phonelauncher` and reopen the launcher. Pinned, Recent and Hidden should all be the same as before.
- [ ] Un-hide and unpin, then force-stop and reopen. The changes should stick.
- [ ] Everything survives a phone reboot (needs approval before rebooting).

## 9. Install or uninstall while the launcher is open
These checks change what's on the phone, so get approval first and use a small throwaway test APK.
- [ ] With the launcher in front, run `adb -s bf6bf2d3 install test.apk`. The new app appears in the right A–Z spot without a restart.
- [ ] Run `adb -s bf6bf2d3 uninstall <test.pkg>`. The app disappears without a crash.
- [ ] Uninstall an app that's hidden, pinned, or recent. Nothing should break, and no section or the Hidden list should show a ghost entry.
- [ ] Update an app in place with `adb install -r`. It should still show only once, with its icon and name current.
- [ ] Watch `adb -s bf6bf2d3 logcat -b crash` the whole time. There should be no crashes.

## 10. First-time elderly user
- [ ] Every word on screen is plain, with no jargon.
- [ ] Every tap target is at least about 1 cm (about 48dp) and spaced so it's hard to hit the wrong one.
- [ ] Text is readable at the phone's current font size (this phone uses 0.86, smaller than normal).
- [ ] It's obvious how to get back to the top, how to clear the search, and where hidden apps went.

## Report format
For each failure, give: the step, what I expected, what happened, a screenshot path, and any logcat lines.
