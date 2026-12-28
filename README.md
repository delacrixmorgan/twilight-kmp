# Twilight - Timezone Tracker

![Header](/screenshots/0_header_small.png?raw=true "Header")

## Overview

Personalise your timezones with the ability to time travel! 🕓

## Description

Twilight is a timezone tracking app that makes convert time fun like a fidget spinner. You can easily add fun little nicknames to your locations and travel ahead in time to settle on your next
gaming session!

**a) Customisable Names**

💬 Do you have friends and family that lives in different countries with annoying timezones and you always have trouble knowing whether it is night time at their local time or not?

Fret not! Now, you can have their timezones all in one place with fun little names (optional).

You can just easily add them as:

- “Little Simba 😸”
- “Eggs and Ham 🥚”
- “My Little Princess

💬 Do you work remotely with team members from all around the world and always a pain to setup a meeting time based on everyone's local time?

Sure, you can just Google their local time. But, think about the amount of letters you have to type everytime!

You can just easily add them as:

- "London's Office 🇬🇧"
- "Munich Drinking Buddies 🇩🇪"
- “Japan Animation Team 🇯️🇵️”

**b) Time Travel with the wibbly-wobbly, timey-wimey Spinner**

💬 Yes, you've read that right! You can now travel ahead of time and see what time is it going to be. (Mind blowing, I know).

The measuring tape looking slider, give that a spin and it will transport you through time. You can instantly see the local time of your saved timezones and how they fare up. Then, you can finally make a call with that one of friend of yours without accidentally waking them up.

**c) Dark Mode**

Although the name of the app is Twilight, but we do support both Light and Dark mode. All spectrum of light deserves the same amount of love and attention.

If you made it this far in the description, thank you for your support! Timezones is always been my arch enemy, next to math and physics. Would love to hear about what you think about the app!

In the meantime, go time travel!

[Google Play Store - Twilight Timezone Tracker](https://play.google.com/store/apps/details?id=com.delacrixmorgan.twilight.android)

[Try it in your browser](https://delacrixmorgan.github.io/twilight-kmp/)

## Nerdy Stats

- Kotlin Multiplatform
- Date - Kotlinx Datetime
- Dependency Injection - Koin
- Navigation - Compose Navigation
- Local Storage - Data Store, SQL Delight
- Logging - Kermit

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

## Screenshots

| ![Scroll](/screenshots/1_scroll.gif?raw=true "Scroll") | ![Create](/screenshots/2_create.gif?raw=true "Create") |
|--------------------------------------------------------|--------------------------------------------------------|

![Today](/screenshots/1_today.png?raw=true "Today")

![Form](/screenshots/2_form.png?raw=true "Form")

## License

```
Twilight © by Delacrix Morgan
Licensed under the Creative Commons Attribution-ShareAlike 4.0 International License.
```

[Creative Commons CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/legalcode)