# Twilight - Timezone Tracker

![Who’s awake right now?](/screenshots/header.png?raw=true "Twilight")

## Overview

Who's awake right now, and when are you all?

## Description

Twilight shows the time for the people you care about, wherever they live, and finds the hours when you're all awake.

- **Awake first.** People who are awake are at the top, and people who are asleep are faded.
- **Move time.** Drag the ruler to go through the day, hour by hour or minute by minute, and everyone's time moves with it.
- **Who's it for?** Choose who counts, and Twilight finds the next time that works for you and them.
- **Their hours.** Set when each person is usually awake, night owls included.
- **Share a time** as a picture or as text, with only the people you choose on it.
- **Widgets** for one person, for you and two people, or for you and five (Android).
- **The colour of your day.** The screen is yellow by day, coral in the evening and navy at night. There's a dark theme too.

It runs on Android, iPhone and the web, and fits phones, foldables and tablets.

[Google Play Store - Twilight Timezone Tracker](https://play.google.com/store/apps/details?id=com.delacrixmorgan.twilight.android)

[Try it in your browser](https://delacrixmorgan.github.io/twilight-kmp/)

## Nerdy Stats

- Kotlin Multiplatform, Compose Multiplatform
- Date - Kotlinx Datetime
- Dependency Injection - Koin
- Navigation - Navigation 3
- Local Storage - Data Store, SQL Delight
- Widgets - Jetpack Glance
- Logging - Kermit

How it looks and behaves is in [`docs/redesign/design.md`](docs/redesign/design.md).

## Web

The web version is the same Compose app, compiled to WebAssembly.

Run it locally:

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

Run the tests in headless Chrome. If Chrome isn't installed, point `CHROME_BIN` to another Chromium browser:

```bash
./gradlew :composeApp:wasmJsBrowserTest
```

To publish it, open **Actions > Deploy web app > Run workflow** on GitHub and pick the `main` branch. It runs the tests, builds the
site and deploys it to GitHub Pages. It never runs by itself.

## Speed on Android

`benchmark` measures how long the app takes to open and whether the ruler keeps up with a finger. It also makes the Baseline
Profile and Startup Profile, which tell phones what to compile before the app is first opened. They're in
`composeApp/src/androidRelease/generated/baselineProfiles`; make them again after a big change:

```bash
./gradlew :composeApp:generateReleaseBaselineProfile
```

Measure on a real phone, because an emulator's numbers don't mean much:

```bash
./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.delacrixmorgan.twilight.benchmark.SpeedTest
```

Both add five people to the Twilight that's on the phone and replace it with a test build, so use a phone or an emulator
without your own list on it. With more than one connected, set `ANDROID_SERIAL`.

## Screenshots

| Today | Everyone's awake | Who's it for? | Share |
|---|---|---|---|
| ![Today](/screenshots/today.png?raw=true "Today") | ![Everyone's awake](/screenshots/everyone.png?raw=true "Everyone's awake") | ![Who's it for?](/screenshots/who.png?raw=true "Who's it for?") | ![Share](/screenshots/share.png?raw=true "Share") |

## License

```
Twilight © by Delacrix Morgan
Licensed under the Creative Commons Attribution-ShareAlike 4.0 International License.
```

[Creative Commons CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/legalcode)