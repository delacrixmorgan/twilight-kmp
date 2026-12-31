# Twilight redesign: plan

How to build [`design.md`](design.md) in the app, in ten phases. The app builds and works after every phase, so you can stop, look and change course between any two.

**Phases 0–6 are the redesign.** Sharing (7) and widgets (8) are additions that can ship later. Phase 9 is the release, and can come straight after 6.

| Phase | What you'll see | Depends on |
|---|---|---|
| 0. Groundwork | Nothing new | – |
| 1. Data and time logic | Nothing new | 0 |
| 2. Colour and type | Old screens in the new colours and font | 0 |
| 3. Today | The new home screen, ruler and all | 1, 2 |
| 4. Add and Edit | One screen in place of three | 1, 2, 3 |
| 5. Who's it for, and Settings | A sheet to choose who counts; new Settings with your own awake hours | 4 |
| 6. Every device | Foldables, accessibility, iOS and web finished | 5 |
| 7. Share | Share a time, with only the people you choose | 6 |
| 8. Widgets | Android home screen widgets | 1, 2 |
| 9. Release | Store listing, upgrade test, version bump | 6 or later |

## Decisions needed

| # | Decision | Needed by | Suggested |
|---|---|---|---|
| 1 | OK to download Red Hat Display from Google Fonts (3 files, SIL Open Font License)? | Phase 0 | **Decided 29 December 2026: yes, added.** Lato, already in the app, is the fallback, but the numerals would look different. |
| 2 | Show people by **name** by default? The app shows the place today, so anyone who never changed that setting would see names after updating. | Phase 5 | Yes. Every saved person already has a name, and anyone who did choose keeps their choice. |
| 3 | Is a custom place name still needed when adding someone? | Phase 4 | No. Saved ones are kept, and picking "Penang" in search will show Penang. |
| 4 | Follow the phone's 12- or 24-hour setting by default? The app always starts at 24-hour today, so anyone on a 12-hour phone who never touched that setting would see it change. | Phase 1 | **Decided 29 December 2026: yes.** Anyone who did choose keeps their choice. Mention it in the release notes. |
| 5 | Move to Navigation 3? Google's guide strongly recommends it, and a version for Android, iOS and the web is out (1.2.0). | Phase 3 | **Decided 30 December 2026: yes,** when Today becomes the start screen. The screens and web addresses are being rewritten then anyway, so it's never cheaper. If Back, refresh or links on the web get worse, stay on Navigation 2. |

Three other things only Morgan can do:

| When | What |
|---|---|
| End of phase 3 | Drag the ruler on a real Android phone for a few minutes |
| Phase 9 | OK the download of an Android 7 system image for the upgrade test (only Android 12 and newer are on this Mac) |
| Phase 9 | Sign the release and upload it to the Play Store. The project has no signing set up |

## What must not break

- **Saved people.** An update keeps every person, name, custom place name and time zone. Everyone starts with 7:00 to 23:00.
- **Saved settings.** Theme, clock and label choices carry over, and **every choice works after every phase**. Clock gains a third choice, System, for people who never picked one. Someone on the 12-hour clock never gets a half-finished Today.
- **iOS and web.** They share this code, so both must build and run after each phase, even before their own polish in phase 6.
- **Web Back, refresh and links.** They work today and are covered by `BrowserHistoryTest`. The one planned change is a refresh halfway through adding someone (phase 4).
- **Foldable layouts.** `TodayLayout.kt` already handles compact, wide, book and tabletop. Keep it, and its tests.

## How the code is built

Follow Google's [Recommendations for Android architecture](https://developer.android.com/topic/architecture/recommendations) in every phase (read 30 December 2026). The app already has a data layer behind repositories, one activity, Compose, flows and `collectAsStateWithLifecycle`. What changes:

- **View models don't navigate.** Every `onAction` takes a `NavHostController` today. New ones take only the action. The screen gets plain functions such as `onOpenSettings`, and the nav host decides where they go.
- **No events from a view model to the screen.** The screen opens links itself. When something must finish first, such as saving a person, the view model says so in its state and the screen reacts.
- **One `uiState` per screen,** a `StateFlow` built from the repositories with `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), …)`. That also stops the minute clock when nobody is looking.
- **View models belong to screens.** The ruler and the awake-hours bar get a plain state class instead (`TimeRulerState`), so they can be reused and tested alone.
- **Dependencies come through the constructor.** Drop `KoinComponent` from view models, and `by inject()` from repositories, as each file is touched.
- **Every new view model has tests,** with fakes and not mocks. There are none today. With `WhileSubscribed`, a test has to collect the state before reading its `value`.

Change old code when its phase replaces it, not in a separate clean-up.

**Not followed, on purpose:** Hilt (Android only, so Koin stays), a domain layer and a model per layer (for bigger apps; `data/daylight` is enough), and renaming what already exists.

---

## Phase 0: Groundwork

**Goal:** be able to prove later that nobody's data was lost.

- Create a `redesign` branch from `main`.
- **Finish the "before" copy for the upgrade test.** A debug build of the current version, made from `a1d93f3`, is saved at `captures/upgrade-test/twilight-2026.03-17-debug.apk`. Git ignores that folder, so it exists only on this Mac and `git clean -x` would delete it. It has no people in it yet, so:
  - Install it on a virtual device and add six people: one with a custom place name, one on a half-hour offset, one across the date line, one with a long name, and two sharing a zone.
  - Choose the 12-hour clock, Dark, and names with GMT.
  - Close the app, then copy its database and settings files into the same folder. The upgrade can then be repeated from the same starting point.
  - Save what the current web version keeps in the browser for the same people, to use as a test file in phase 1.
- Build and run the current iPhone app in a simulator. Its tests pass, but the full app hasn't been built on this Mac during this work, so find any problem before changing things.
- In `composeApp/build.gradle.kts`, set `schemaOutputDirectory` and `verifyMigrations` for SQLDelight, then generate `1.db`. **Do this before touching `LocationEntity.sq`**, or there's no record of the old schema to check against.
- Add the Red Hat Display files (400, 500, 600) and their licence to `composeResources/font`, once decision 1 is made.

**Done when:** `1.db` is in the repo, the saved copy has its sample people, the iPhone app runs, and the existing tests still pass: 41 on Android, 41 on iOS and 61 on the web (all pass as of 29 December 2026).

## Phase 1: Data and time logic

**Goal:** the app knows who's awake, and when everyone is. All of it is plain Kotlin with tests; nothing on screen changes.

**Awake hours**
- `1.sqm`: add `wakeMinute` (default 420) and `sleepMinute` (default 1380) to `LocationEntity`. Update the `.sq` queries, `Location` and `LocationRepositoryImpl` to match.
- `WebLocationRepository`: add the same two fields to `LocationRecord` with the same defaults, so lists already saved in browsers still load.
- `PreferencesRepository`: save your own awake hours, who counts, and whether the one-time hint has been used. No saved choice means Everyone; otherwise it's a list of people's ids.
- `DateFormatPreference` gains `System` as its default. `TwentyFour` and `Twelve` keep their saved names. Read the setting per platform: `DateFormat.is24HourFormat` on Android, the locale's hour format on iOS and in the browser. Pick up a change when the app comes back to the front.
- A name can now be empty. Store it as empty text, so the table doesn't change for it, and show the city instead.

**Time logic**, in a new `data/daylight` package
- `TimeState`: for a person and a moment, their local time, whether they're asleep, just up, near bedtime or simply awake, and the weekday if it isn't the same date as yours.
- `peopleInOrder()`: awake first, then furthest ahead.
- `sharedAwake()`: the stretches when you and the chosen people are all awake, from one day back to three days ahead (the ruler's range, plus 24 hours to look for the next one). Build each person's awake stretches as real moments in their own zone, then keep the overlaps. Work them out when people, hours or the choice change, and keep the result; the ruler only reads it while moving.
- `nextShared()`: the stretch in progress, or the next one, **always counted from now** and not from the time on screen. It also says where a tap should land: one hour in, or the middle of a stretch under two hours, on a quarter hour.
- `formatSpan()` ("+6 h 25 min", then "+1 day 6 h"), `formatOffset()` ("GMT+5:30", for the moment being shown) and the wording of both bottom lines.
- Times in both clocks, with "am" or "pm" as a separate piece because it's drawn smaller.
- `parseTime()`: 15:10, 15.10 and 1510, and nothing that isn't a time. Your own time and awake hours both use it.
- A clock that emits at the start of each minute. Today's screen doesn't update by itself at the moment.

**Fix on the way:** `TodayViewModel` hides your own time if the device's zone isn't in `KairosRepository`. Fall back to the zone's own name.

**Tests to write**
- Awake hours that run past midnight, such as 10:00 to 02:00.
- Offsets of 30 and 45 minutes, and people either side of the date line.
- The days clocks change, for you and for someone else.
- No shared time at all, one that starts tomorrow, one in progress, and people awake around the clock.
- Having scrolled past today's stretch, today's is still the one offered.
- One person chosen, several, and everyone; a chosen person who's then removed; someone added while a choice is set.
- Weekdays once you've moved past midnight: someone whose date is still today shows today's weekday.
- "Just up" and "bed soon" for hours that run past midnight.
- Midnight and noon on the 12-hour clock.
- Clock: never chosen follows the phone; an old saved 24-hour or 12-hour choice stays.
- Typed times: every accepted form, 24:00 and 7:60 refused, and staying on the day being shown.
- An old web list without the new fields, using the one saved in phase 0.

**Done when:** the new tests pass and `verifySqlDelightMigration` passes against `1.db`.

## Phase 2: Colour and type

**Goal:** the Marigold and Dark 1 colours exist in one place, and everything uses them.

- `ui/theme/Daylight.kt`: both sets of colour stops, the straight-line mix (not Compose's `lerp`), the choice of text colour by contrast (pure black or white when the usual pair is too weak), and the fading rule.
- **The no-flashing rule** in the same file, as a plain function of the time shown and the clock, so it can be tested without a screen.
- `TwilightColors` (background, text, accent, button, button label), passed down with a `CompositionLocal`.
- `Type.kt`: Red Hat Display with tabular digits, and the rule for larger text: grow up to 40, then stop. Also change `fontsReady()` in `wasmJsMain/main.kt`, which waits for the old fonts by name.
- Fill Material's colour scheme from `TwilightColors`, so the old screens still look right until they're replaced.
- **System bars:** `MainActivity` picks dark or light icons from the theme. With Marigold, Light mode is navy at night, so it has to follow the text colour instead. iOS needs the same.
- **Start-up flash:** the Android window is always light before the app draws. **Decided 30 December 2026:** the splash is `#10121B` with the logo in the middle, in both themes, so the logo stands out. The same on the iPhone launch screen and the web loading page.

**Tests:** the colour at each stop and halfway between two; text contrast for all 1,440 minutes in both themes, never under 4.5:1. The same for hint text and unchosen settings. Flashing: feed it fast flings and shakes across nightfall, and count at most 3 flashes in any second, where a flash is a pair of brightness changes of 10% or more.

**Done when:** the old app runs in the new colours in both themes, with readable system bar icons at 13:00 and 23:00.

## Phase 3: Today

**Goal:** the new home screen. This is the largest phase, so it goes in this order.

1. **Navigation.** Today becomes the start screen, and Settings a normal screen with Back. Remove `DashboardScreen`, the two files in `nav/dashboard`, and the navigation-suite library. Give Settings its own web address (`#settings`) in `BrowserHistory.kt`. Move to Navigation 3 here (decision 5), and rewrite `BrowserHistory.kt` for it. The old screens that stay for now lose their `NavHostController` too, since it goes away with Navigation 2.
2. **Header, list and bottom lines** at the current time, with the wording and positions from `design.md`.
   - Build the 12-hour clock, GMT offsets and names or cities here, not later. The old Settings screen can already turn them all on.
   - The icons keep fixed places. Nothing replaces them, not even Undo.
   - **Build it to resize from the start:** measure text and place things by what fits, never at fixed heights. Both arrangements of the bottom lines belong here, not in phase 6.
   - "Everyone" is plain text for now. It gets its arrow, and starts to open something, in phase 5.
   - Turn the files in [`icons`](icons) into Android vector files in `composeResources/drawable`. Compose can't load SVGs on Android.
3. **The ruler.** New `ui/component/TimeRuler.kt`, drawn on a `Canvas`, replacing `VerticalScrollWheel`. Work out scale, ticks and labels in plain functions, so they can be tested without a screen.
   - Its position, speed and gear live in `TimeRulerState`. `TodayViewModel` hears only when the minute changes.
   - Then gears, fling and haptics, and a tap to go straight to a time.
   - "Now" on the ruler once you've moved away.
   - Moving the ruler should redraw it, not rebuild the whole screen. Only the texts whose minute changed should update.
4. **Moving time.** The "Back to now" button under the ruler, tapping the bottom line, and typing your own time.
   - Use the no-flashing rule for the background. In Dark there's nothing to do, because the background never changes.
   - Typing: a number keyboard, the old time selected, and the field staying clear of the keyboard.
   - Hold the order while the ruler moves, flings or glides. Rows slide once, when it stops.
   - Hold the chosen time as a moment, not as a distance from now, so it doesn't drift as minutes pass.
   - Open at now after 5 minutes or more in the background, and after the app has been closed.
5. **First open,** and the one-time hint after the first person is added.

Settings and the three old form screens still open from here, in their old layout. So does the Delete or Edit dialog, until phase 4. Leave the Share icon out until phase 7.

**Tests:** tick and label spacing in each gear; speed to scale; the range limits; a fling or a tap settling on a quarter hour; telling a tap from a short drag; the order holding until the ruler stops; opening at now after 5 minutes away, but not after 4; which arrangement of the bottom lines is used at 100%, 130% and 200%; `TodayViewModel` with fake repositories. Update `BrowserHistoryTest`.

The app still shows cities by default until phase 5, so choose names in Settings before comparing with the screenshots.

**Done when:** it matches screenshots 01, 06–11, 18 and 20–22 in both themes (apart from the arrow by "Everyone" and the Share icon), the 12-hour clock and GMT offsets fit on a 360-wide phone, and dragging stays smooth in a release build on a real phone. **Try this one by hand before going on:** the ruler's feel is what makes or breaks the app, and numbers from a mouse on a canvas will need tuning for a thumb.

## Phase 4: Add and Edit

**Goal:** one screen in place of three, and search that finds what people type.

**The screen**
- New `ui/person` with one screen and view model, opened by `Routes.Person(id)`: with an id it edits, without one it adds.
- **Look:** flat, like Today. The fields are `BasicTextField` with our own label and line, not Material's filled field.
- The awake-hours bar and its two times as their own component; Settings uses it too. It and the city list follow the 12-hour clock from the start.
- The name is optional, and Add appears as soon as there's a city.
- Leave your own city out of the popular list, but not out of search.
- Times under the bar can be typed to the minute. Try this with a real phone keyboard: the field must stay visible above it.
- Keep half-typed input when the app is closed in the background (`SavedStateHandle`). That doesn't survive a browser refresh, so on the web a refresh halfway through adding starts the form again. Today it's kept, but today the form is three screens long.
- Remove sits under the awake hours, and is hidden while the city list is open. Undo has no timer: it goes when you move time, open anything else, or leave for 5 minutes. Delete the person at once and keep a copy in memory, so closing the app can't bring them back by surprise. Undo puts the same person back, with the same id and the same place in who counts.

**Search**, in its own class with tests
- Two bugs to fix. `SelectZoneViewModel` strips the spaces from what you type, so "New York" and "Kuala Lumpur" find nothing. And Jakarta, Makassar and Jayapura share one keyword list although their times differ, so searching for one also offers the other two.
- Match the zone's own city first, then other places in its list. Return the place that matched, so Penang is saved as Penang.
- Ignore accents and capitals. Accept "UTC+8", "+5:30" and "GMT-3".
- Go through keyword lists shared by zones with different times, and split them.
- If this still misses too many places, add a proper city list as a separate piece of work. [There](https://github.com/dena-sohrabi/There) (MIT licence) is a good reference; credit it if any code or data is reused.

**Remove:** `ui/form`, `LocationFormRepository` with its data store, the old dialog, and their web addresses. An old `#location/…` link should open Today. Replace the form tests in `BrowserHistoryTest` and `PlatformModuleTest`.

**Tests:** the search, and the person view model with fakes: adding with only a city, editing, removing, and getting half-typed input back.

**Done when:** it matches screenshots 02–05, 15, 16 and 23; adding someone takes just a city and one tap; and people saved by the old version open and save correctly.

## Phase 5: Who's it for, and Settings

**Goal:** shared times are about the people you mean, and the last old screen goes.

**Who's it for?**
- New `ui/who`, a bottom sheet that leaves Today in use above it. It's part of Today, so it uses `TodayViewModel` and has none of its own. Use Material's standard (not modal) sheet, `BottomSheetScaffold`, with the shadow, tint and dimming turned off. "Everyone" on Today gets its arrow and opens it.
- Back closes the sheet before anything else. It has no web address of its own; a refresh opens Today.
- The ruler shrinks and zooms out while the sheet is open.
- The bottom lines and the thick ticks on Today follow the choice. The list of people doesn't change.
- The shared time on the sheet updates as boxes are ticked, using the same logic as Today.
- Each box says its name and whether it's ticked with TalkBack and VoiceOver. Opening the sheet moves focus into it, and closing it moves focus back to "Everyone".

**Settings**

- New Settings, with your own awake hours at the top. Shared times now use them.
- "Show people by" and "Show GMT offset" are two controls for what's one saved value today (`Place`, `PlaceWithGMT`, `Person`, `PersonWithGMT`). Keep saving that value, so nothing needs converting. Only its default changes (decision 2).
- Choices are filled pills of our own, and GMT offset is Material's `Switch` in our colours. Screen readers should announce them as a choice and a switch. Choices move under their name, one to a line, when they don't fit.
- App Info folds in here; `#app-info` opens Settings.
- **Clean up:** delete `NavEffect`, `NavEffectHandler` and `EffectEmitter`, `ui/component` files nothing uses, the old colours, the Lato and League Spartan fonts, and the Material icons and `com.composables` libraries if nothing needs them. Smaller downloads, most of all on the web.

**Done when:** it matches screenshots 12, 13, 17 and 24 in both themes, the choice survives closing the app, and no old screen is left.

## Phase 6: Every device

**Goal:** as good on a foldable, an iPhone and a browser as on an Android phone.

- **Large screens:** wide, book and tabletop layouts with the new look, plus a phone in landscape. Screenshot 19 is the target for unfolded. Keep the middle clear: read the fold from `WindowInfoTracker` on Android, and from the reserved regions on iPhone Duo.
- **Accessibility**
  - The ruler works with TalkBack and VoiceOver (15 minutes per swipe) and with arrow keys.
  - "Asleep" is always said, never shown by fading alone.
  - Check every screen at 130% and 200% text, and at the largest iPhone accessibility size.
  - Voice Control and Switch Control can reach everything; typing a time is the way round the ruler.
  - With animations turned off, jump instead of gliding, and change the background only when the ruler stops.
- **iOS:** status bar colour, swipe back, haptics, and the ruler against the Control Center edge.
- **Web:** mouse drag and wheel on the ruler, keyboard, Back and refresh, and the size of the download. That's 4.9 MB if the host compresses `.wasm` files and 14.3 MB if it doesn't, so check the host before release.
- Go through the rest of "Not drawn yet" in `design.md`, and update it with what was decided. Done: it's now "Not drawn, but decided", and what's left for phase 8 is under "Not built yet".

**Done when:** each platform has been run and looked at in both themes, and all tests pass on Android, iOS and web.

## Phase 7: Share

**Goal:** settle a time with people who don't have the app.

- Turn on the Share icon, and add the share screen and card.
- **Only the chosen people go on the card and in the text.** The line under the title says who that is and opens "Who's it for?".
- Draw the card to an image from the same composable people see.
- Hand it over per platform: Android's share sheet (needs a `FileProvider`), iOS's share sheet, and in the browser its share menu or a download.
- Copy as text, in plain lines that read well in any chat app.
- The card and the text both follow the 12-hour clock.

**Done when:** a card shared to a chat app matches `share-card.png`, screenshot 14 matches, nobody who wasn't chosen appears in the picture, the text or the image file's name, and the pasted text is correct for a date when the clocks have changed.

**Built 31 December 2026.** What was settled on the way is in `design.md`, under "Share" and "Not drawn, but decided".

## Phase 8: Widgets

**Goal:** the time for your people without opening the app. Android first.

- Add Jetpack Glance, and the large, wide and small widgets, with a screen to pick who's on each one, in every size.
- Refresh when people or settings change.
- Follow the clock chosen in Twilight. System is the easy case; the other two can differ from the phone's own setting.
- iPhone widgets come after Android's. They need a WidgetKit extension written in Swift, and `widgets-iphone.png` shows the styles they must survive.

**Try this first, because it could change the design:**
- Android limits how often a widget may update, so the time itself should be a system `TextClock` set to each person's zone. Colour, order and "asleep" can only change when the widget refreshes, so they may lag by some minutes.
- Widgets generally can't use an app's own font, so the numerals may have to be in the system font.

Build one small widget, look at it, then decide on the rest.

**Done when:** the times stay right overnight, after a restart and after changing time zone.

**Built for Android 31 December 2026,** and checked on Android 12 and 17. What was settled on the way is in `design.md`, under "Widgets" and "Not drawn, but decided". Still to do:

- iPhone widgets.
- A look at the widgets on Android 11 or older, where colours, corners and the picture in the widget list work differently. The Android 7.0 check in phase 9 can cover it.

## Phase 9: Release

- **Upgrade test:** install the build saved in phase 0 with its saved people, then update over it. Use a debug build of the new version, since Android only updates an app signed with the same key. The Play Store version is signed differently, so also check a real update through a Play testing track before release. Check people, custom place names, settings and first launch. Repeat on the oldest Android version supported (7.0), and add each widget there.
- **Speed on Android:** add a Macrobenchmark test for opening the app and dragging the ruler, and use it to make a Baseline Profile and a Startup Profile. R8 is already on for release builds; check the app in one, not only in debug.
- Go through the main journeys on a phone, a foldable, an iPhone and a browser.
- Update `README.md`, the Play Store screenshots and description, and `PRIVACY_POLICY.md`: say that awake hours and who you choose stay on the device, that a picture or text goes only where you send it, and drop its mention of an unfinished location being kept in the tab.
- Bump the version (now 2026.03, build 17), on iOS too.
- Release to a small share of Play Store users first and watch Crashlytics.

**Prepared 31 December 2026** as 2027.01 (18), since it will most likely come out in January.

- **Upgrade test:** passed on Android 12 and on the web, from the copy saved in phase 0. Everyone, "Penang", Dark, the 12-hour clock and GMT offsets were kept, and everyone got 7:00 to 23:00.
- **Speed:** the new `benchmark` module makes both profiles and measures opening and dragging. On an emulator, opening took 353 ms with them and 371 ms without, too close to call. While dragging, Twilight's own work is about 5 ms a frame; the rest was the emulator's graphics. Only a real phone gives numbers to go by.
- **R8:** the shrunk build was used for the store captures, on a foldable in all three states, and with two widgets.
- **Store:** the text, release notes and three sets of pictures are in [`store/google-play`](../../store/google-play/listing.md).
- **Privacy policy:** it now says that a phone's own backup can include Twilight's data, because Android's backup is on. It names Crashlytics instead of Firebase Analytics, which the app doesn't have.

Still to do:

- The upgrade test and the widgets on Android 7.0. Google's server refused the download on 31 December.
- `SpeedTest` on a real phone.
- Choose the store pictures.
- Sign the release, then a real update through a Play testing track, then a small share of users.
- Merge into `main` before the release: the privacy policy that the app links to is the one there.

---

## Checks for every phase

```bash
./gradlew :composeApp:testDebugUnitTest
```

```bash
./gradlew :composeApp:verifySqlDelightMigration
```

```bash
./gradlew :composeApp:iosSimulatorArm64Test
```

```bash
./gradlew :composeApp:wasmJsBrowserTest
```

The web tests need Chrome, or `CHROME_BIN` pointing to another Chromium browser. Then run the app and compare it with the screenshots in both themes.

## Biggest risks

| Risk | What we do about it |
|---|---|
| The ruler feels wrong under a thumb | Tune it by hand at the end of phase 3, before building on it |
| An update loses someone's people | Old schema saved in phase 0, migration checked in phase 1, real upgrade in phase 9 |
| Shared hours are wrong around clock changes | Worked out from real moments in each zone, with tests for those days |
| A time you moved to is mistaken for the current time | "Back to now", "Now" on the ruler, and opening at now after 5 minutes; check it with someone new to the app in phase 3 |
| A picture shows someone it shouldn't | Card and text are built only from the chosen people, with a test |
| Fast scrubbing flashes the whole screen | The no-flashing rule, with a test that counts flashes |
| Dragging stutters on older phones | Redraw only the ruler; measure a release build |
| Widgets can't look like the design | One trial widget before the rest |
