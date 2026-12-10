# Deck Timer

A distraction-free presentation timer for Android. Put the phone on the podium, press Start, and read your remaining time from across the stage.

| Normal | Wrap up | Finish now | Overtime |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/timer-normal.png" alt="Timer at 12:34, white digits on charcoal" width="190"> | <img src="docs/screenshots/timer-warning.png" alt="Timer at 01:47, black digits on amber" width="190"> | <img src="docs/screenshots/timer-critical.png" alt="Timer at 00:21, white digits on red" width="190"> | <img src="docs/screenshots/timer-overtime.png" alt="Timer at +01:02, white digits on bright red" width="190"> |

| Landscape with analog corner clock | True black with digital corner clock |
| :---: | :---: |
| <img src="docs/screenshots/landscape-analog-clock.png" alt="Landscape timer with a small analog clock in the top-right corner" width="400"> | <img src="docs/screenshots/landscape-true-black.png" alt="Landscape timer with green digits on black and a small digital clock" width="400"> |

| Setup |
| :---: |
| <img src="docs/screenshots/setup.png" alt="Setup screen with talk length presets, warning times and options" width="260"> |

## Features

**Readable from a distance**
- The countdown is as large as the screen allows, in portrait and landscape.
- Digits all have the same width, so the clock does not jitter as it counts.
- A thin bar along the bottom edge shows how much of the talk has passed.

**Color-coded pacing**

| State | When (default) | Standard look | True black look |
| --- | --- | --- | --- |
| Normal | From the start | White on charcoal | Green on black |
| Wrap up | 20% or 2:00 left, whichever comes first | Black on amber | Amber on black |
| Finish now | 0:30 left | White on red | Red on black |
| Overtime | After time is up | Alternates white on red and red on black, with a `+` | Alternates red and white on black, with a `+` |

**Setup**
- Presets for 5 (lightning), 15, 20, 30, 45 and 60 minutes, plus a custom length in minutes and seconds.
- Adjustable yellow and red warnings. Each can be turned off.
- Optional time-of-day clock in the top-right corner of the timer, analog or digital. Off by default.
- Count down to show the time left, or count up to show the time elapsed. Colors and vibrations follow the time left either way.
- Count overtime, haptic cues and true black can be switched on or off. Settings are remembered.

**Safe on stage**
- Reset has to be held for 0.8 seconds. A short tap only shows a hint, and so does the back gesture.
- The screen stays on while the timer runs. Pausing or resetting releases it.
- The timer shows above the lock screen during a talk (Android 8.1 and later).
- Time is measured against the system's monotonic clock, so backgrounding the app or a sleeping CPU causes no drift.

### Good to know

- On short talks the warnings adapt: a yellow time that is not shorter than the talk is ignored, and red covers at most the second half.
- Deck Timer does not run a background service. If you leave the app, the time stays correct, but vibration cues may be late or missing until you return.
- The first time you start a talk, Android may show a "Viewing full screen" card over the timer. Tap **Got it** once, before you are on stage.
- Counting up, the clock simply carries on past the end of the talk, and the line above it shows how far over you are.
- With overtime off, the timer stops when time is up. **+1 min** starts it again.

## Download

Get the APK from the [latest release](https://github.com/jpdenzer/deck-timer/releases/latest) and open it on your phone (Android 8.0 or later). Android will ask you to allow installs from your browser or file manager.

If you have the 1.1.0 test build, uninstall it first: it was signed with a different key.

Releases from 1.1.1 on are signed with this certificate. To check a download, run `apksigner verify --print-certs deck-timer-*.apk`.

```
SHA-256: E8:01:4B:5C:3A:72:9F:AB:6C:A0:32:2F:48:E7:33:68:D5:6C:AA:49:5F:0F:37:7A:6D:99:C9:CD:1E:96:22:9A
```

## Build and install

You need:
- JDK 17 or later
- Android SDK with Platform 35. Set `ANDROID_HOME`, or put `sdk.dir=/path/to/Android/Sdk` in `local.properties`.

```bash
./gradlew assembleDebug        # APK lands in app/build/outputs/apk/debug/
./gradlew installDebug         # build and install on a connected device
./gradlew testDebugUnitTest    # timer engine tests
```

To install a built APK yourself:

```bash
adb install -r app/build/outputs/apk/debug/deck-timer-*.apk
```

Debug builds install as **Deck Timer Test**, next to the released app.

`./gradlew assembleRelease` produces a minified APK. It is unsigned unless a signing properties file is available (see `app/build.gradle.kts`). The release key is never stored in this repository.

Requires Android 8.0 (API 26) or later. The only permission is `VIBRATE`.

## Versions

Debug builds carry the version being worked on plus the time they were built, for example `1.1.1-test.1209.1530` for December 9 at 15:30. You can see it:
- in the APK name: `deck-timer-1.1.1-test.1209.1530.apk`, or `deck-timer-1.1.1.apk` for a release
- in the app, at the bottom of the setup screen and under **About Deck Timer**
- in Android's App info for Deck Timer

[CHANGELOG.md](CHANGELOG.md) lists what each version changed. With every update, raise `versionCode` and `versionName` in `app/build.gradle.kts` and add an entry there.

## Project layout

```
app/src/main/java/com/decktimer/app/
├── MainActivity.kt      Single activity: screen switching, keep-screen-on, system bars
├── ui/theme/            Color scheme, pacing colors, type
├── ui/components/       Countdown text, corner clock, progress bar, hold-to-reset button, setting rows
├── ui/screens/          Setup and timer screens
└── viewmodel/           Timer engine, timer state, settings, haptic cues
```

`TimerViewModel` stores the moment the timer reaches zero, on the `SystemClock.elapsedRealtime()` clock. A coroutine wakes once per displayed second and recalculates the remaining time from that moment, so errors never add up.

## Credits

Created by [Juan Denzer](https://github.com/jpdenzer). Developed using [Claude Code](https://claude.com/claude-code), Anthropic's AI coding tool.

## License

[MIT](LICENSE)
