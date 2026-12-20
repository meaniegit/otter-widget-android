# Otter for Android

A port of meaniegit's Omarchy/OWL `otter` widget to a standard Android app + home-screen app widget.

- Package: `com.meaniegit.otter`
- Min SDK: 26 (Android 8.0)
- Target SDK: 34 (Android 14)
- No root, no custom launcher, no Omarchy required.

## Install

Copy `OtterWidget.apk` to the Pixel and open it. Android will ask to allow unknown/sideloaded apps. Alternatively:

```sh
adb install -r OtterWidget.apk
```

Then:

1. Open the **Otter** app once. This is the full interactive version; drag on it to scritch behind the ears.
2. Long-press an empty area of the Pixel home screen, choose **Widgets**, then **Otter**, and place the widget.
3. Tap the otter to pet it, tap again right after for a tickle, tap the fish to feed it, tap the water to splash, tap the sky to make it look, and tap the reeds on the left to cycle rain `auto` → `on` → `off`.
4. At night (22:00–07:00) or after five minutes idle it sleeps; tap once to make it peek, again quickly to wake it.

Rain follows `wttr.in` every 30 minutes when the phone has internet. Offline means no real rain; manual rain still works.

## Build from source

The local release APK was signed with `otter-release.jks` (keystore password `otter123`, alias `otter`, key password `otter123`), which is intentionally not published. If you build from a clean checkout without that file, the release build falls back to Android's debug signing key so it is still installable.

```sh
./gradlew :app:assembleRelease :app:assembleDebug
```

Artifacts:

```text
app/build/outputs/apk/release/app-release.apk
app/build/outputs/apk/debug/app-debug.apk
```

## Source mapping

| OWL widget | Android port |
| --- | --- |
| `Canvas { sprite/rect/circle/text/arc }` | `OtterArt.kt` drawing to Android `Canvas` |
| `clock every 1s`, `time` frame clock | wall clock + `SystemClock.elapsedRealtime()` |
| `state ... persist` | `SharedPreferences` in `OtterStateStore.kt` |
| `source wx = http(wttr.in)` | coroutine HTTP fetch in `OtterWidgetProvider.kt` and `OtterView.kt` |
| `onTap` / `onDrag` | `OtterLogic.kt`; widget taps use 16 transparent cells because Android app widgets cannot receive raw touch coordinates |
