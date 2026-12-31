# Twilight redesign: design

How the new Twilight looks and behaves. Every screen is in [`screenshots/`](screenshots); the playable version is on the [design canvas](https://claude.ai/artifact/8Uii3s8kPjfZjgivubTBQD) (private to Morgan). The build order is in [`plan.md`](plan.md).

Where this file and a screenshot disagree, this file wins. Sizes are in dp/sp, measured on a 390 × 844 screen.

## The idea

**Who's around right now, and when are the people I pick all around?**

- One flat colour fills the screen and follows your daylight: yellow by day, coral in the evening, navy at night. **No purple**, except the lavender of your own time at night in the dark theme.
- Big numerals. People who are awake come first; people who are asleep are faded.
- One control: a ruler down the right edge that moves time.
- Quiet and typographic. No characters, illustrations, shadows or jokes in the copy.
- **Flat on every screen.** Text sits straight on the colour, with thin lines and no containers. Material 3 Expressive was tried on every screen, then only on Add, Edit and Settings, and rejected as busy and clunky.

## Screens

![The whole flow](screenshots/flow-map.png)

| Screen | Light | Dark |
|---|---|---|
| First open | [light](screenshots/light/01-first-open.png) | [dark](screenshots/dark/01-first-open.png) |
| Today, with a time typed | [light](screenshots/light/20-type-a-time.png) | [dark](screenshots/dark/20-type-a-time.png) |
| Add someone | [light](screenshots/light/02-add.png) | [dark](screenshots/dark/02-add.png) |
| Add: find the city | [light](screenshots/light/03-add-find-city.png) | [dark](screenshots/dark/03-add-find-city.png) |
| Add: set their hours | [light](screenshots/light/04-add-hours.png) | [dark](screenshots/dark/04-add-hours.png) |
| Add: type an exact time | [light](screenshots/light/05-add-exact-time.png) | [dark](screenshots/dark/05-add-exact-time.png) |
| First person added, with the one-time hint | [light](screenshots/light/06-first-person-added.png) | [dark](screenshots/dark/06-first-person-added.png) |
| **Today** | [light](screenshots/light/07-today.png) | [dark](screenshots/dark/07-today.png) |
| Moving by hours | [light](screenshots/light/08-move-by-hours.png) | [dark](screenshots/dark/08-move-by-hours.png) |
| Moving by minutes | [light](screenshots/light/09-move-by-minutes.png) | [dark](screenshots/dark/09-move-by-minutes.png) |
| Everyone's awake | [light](screenshots/light/10-everyone-awake.png) | [dark](screenshots/dark/10-everyone-awake.png) |
| Late at night | [light](screenshots/light/11-late-at-night.png) | [dark](screenshots/dark/11-late-at-night.png) |
| **Who's it for?** | [light](screenshots/light/12-who-its-for.png) | [dark](screenshots/dark/12-who-its-for.png) |
| Today, with two people chosen | [light](screenshots/light/13-two-people-chosen.png) | [dark](screenshots/dark/13-two-people-chosen.png) |
| Share | [one version](screenshots/light/14-share.png) | same |
| Edit someone | [light](screenshots/light/15-edit.png) | [dark](screenshots/dark/15-edit.png) |
| Removed, with undo | [light](screenshots/light/16-removed-undo.png) | [dark](screenshots/dark/16-removed-undo.png) |
| Settings | [light](screenshots/light/17-settings.png) | [dark](screenshots/dark/17-settings.png) |
| Today, 12-hour clock and GMT offsets on | [light](screenshots/light/18-12-hour-and-gmt.png) | [dark](screenshots/dark/18-12-hour-and-gmt.png) |
| Unfolded or tablet | [light](screenshots/light/19-unfolded.png) | [dark](screenshots/dark/19-unfolded.png) |
| Today, text at 130% | [light](screenshots/light/21-today-text-130.png) | [dark](screenshots/dark/21-today-text-130.png) |
| Today, text at 200% | [light](screenshots/light/22-today-text-200.png) | [dark](screenshots/dark/22-today-text-200.png) |
| Edit, text at 200% | [light](screenshots/light/23-edit-text-200.png) | [dark](screenshots/dark/23-edit-text-200.png) |
| Settings, text at 200% | [light](screenshots/light/24-settings-text-200.png) | [dark](screenshots/dark/24-settings-text-200.png) |

Outside the app: [share card](screenshots/share-card.png), [home screen widgets](screenshots/widgets.png), [iPhone widget styles](screenshots/widgets-iphone.png).

The people are samples and the date is fixed at Tuesday 29 December 2026, 13:05 in Kuala Lumpur. The grey circle in the two "Moving" images is a fingertip, not part of the design.

## Colour

`m` is the minute of your own day (0–1439) at the time being shown, not always now. Between stops, mix the red, green and blue values in a straight line. Compose's `lerp(Color, Color)` mixes in Oklab and gives different colours, so mix the channels directly.

### Light: Marigold

The colour is the background.

| Time | `m` | Colour | | Time | `m` | Colour |
|---|---|---|---|---|---|---|
| 0:00 | 0 | `#1D2340` | | 15:30 | 930 | `#F5CA58` |
| 5:00 | 300 | `#1D2340` | | 17:30 | 1050 | `#F3A850` |
| 6:00 | 360 | `#2A2F4C` | | 18:45 | 1125 | `#EA8554` |
| 6:15 | 375 | `#D98A72` | | 20:45 | 1245 | `#D6705A` |
| 7:15 | 435 | `#F3B184` | | 21:00 | 1260 | `#2A2F4C` |
| 9:00 | 540 | `#F8D795` | | 23:00 | 1380 | `#1D2340` |
| 12:00 | 720 | `#F5CF5F` | | | | |

Coral holds until 20:45, then the sky turns navy within 15 minutes; morning does the same in reverse from 6:00. Keep those two changes short. A slower blend from coral to navy sits on plum for over an hour, and that was tried and rejected.

Text is `#1C1C22` or `#F3EFE9`, whichever has more contrast with the background at that minute. If neither reaches 4.5:1, use pure `#000000` or `#FFFFFF` instead. Everything drawn on the background uses that one text colour. Main buttons are filled with the text colour and labelled in the background colour.

**No flashing.** One quick flick crosses three days, and a whole screen going yellow, navy, yellow several times a second can harm people with photosensitive epilepsy. So in Light, while time is moving:

- The colour trails the ruler, covering about two thirds of the gap every 200 ms.
- It waits until the time has been on the other side of night for 400 ms before switching between dark and light text. Until then it keeps the last colour from its own side.
- With animations turned off, the colour changes only when the ruler stops.

Without this, fast scrubbing reached 12 flashes a second in a simulation. With it, the worst case was 2.5; the accepted limit is 3. The numbers always follow the ruler at once; only the colour waits.

### Dark: Dark 1

The background is `#10121B` all day and text is `#F3EFE9`. The daylight colour moves into an accent, used **only** for:

- your own time
- the ruler's centre marker, and its thick "all awake" ticks
- the fill of main buttons, "Back to now" and ticked boxes, chosen settings and a switch that's on (what's on them is `#10121B`)

Other people's times stay in the text colour.

| Time | `m` | Accent | | Time | `m` | Accent |
|---|---|---|---|---|---|---|
| 0:00 | 0 | `#969DCC` | | 15:30 | 930 | `#F5CA58` |
| 6:00 | 360 | `#969DCC` | | 17:30 | 1050 | `#F3A850` |
| 6:15 | 375 | `#EFA58A` | | 18:45 | 1125 | `#EF9063` |
| 7:15 | 435 | `#F3B184` | | 20:45 | 1245 | `#E58372` |
| 9:00 | 540 | `#F8D795` | | 21:00 | 1260 | `#969DCC` |
| 12:00 | 720 | `#F5CF5F` | | | | |

Don't make a dark theme by darkening Marigold: dark yellow turns brown. That version was tried and rejected.

### Legibility

| Text | Starts at | Must reach |
|---|---|---|
| Name of someone asleep | 74% opacity | 4.5:1 |
| Time of someone asleep | 55% opacity | 3:1 |
| Hint text in a field | 68% opacity | 4.5:1 |
| Settings you haven't chosen | 74% opacity | 4.5:1 |
| Country under a city | 80% opacity | 4.5:1 |

If a starting opacity misses its target on the current background, raise it until it passes, up to 100%.

Full-strength text always reaches 4.5:1. In Light it needs pure black or white for about 6 minutes a day, while the sky changes over near 6:10 and 20:48 (lowest 4.7:1). In Dark, the accent never drops below 6.8:1.

## Type

**Red Hat Display** in weights 400, 500 and 600. It's free under the SIL Open Font License. Digits are always tabular (`tnum`), so times don't jitter while they change.

| Use | Size | Weight | Letter spacing |
|---|---|---|---|
| Your time | 72 | 400 | −0.045 em |
| Other people's times | 50 | 400 | −0.04 em |
| Awake hours | 40 | 400 | −0.04 em |
| Screen title | 34 | 400 | −0.03 em |
| First-open question | 30 | 400 | −0.02 em |
| Name and city fields, and times in the city list | 26 | 400 | −0.02 em |
| Main button | 17 | 600 | 0 |
| "Back to now", and Done on the sheet | 16 | 600 | 0 |
| Names, bottom lines, settings, links | 17 | 500 (setting names and the links in Settings 400) | 0 |
| Title of the "Who's it for?" sheet | 26 | 400 | −0.02 em |
| Shared time on that sheet | 34 | 400 | −0.04 em |
| Field labels | 15 | 500 | 0 |
| One-time hint | 14 | 500 | 0 |
| Ruler labels | 13 | 500 ("Now" 600) | 0 |
| "am" or "pm" beside your time | 16 | 500 | 0 |
| "am", "pm" or GMT offset beside other people's times | 14 | 500 | 0 |

24-hour times have no leading zero: `6:05`, not `06:05`.

**Underlined text can be tapped,** and does nothing else. A thin line across a whole field is different: it means you can type there. In Settings, a chosen option is a filled pill, never an underline, and the links at the bottom are plain.

### Larger text

People can set text to 200% and nothing overlaps, is cut off or disappears.

- Text grows with the system setting until it reaches 40. Anything already 40 or more stays as it is, so names double while the big times hold still.
- "Back to now" and the ruler's labels stop at 150%. Icons grow to 32.
- **Bottom of Today:** when "Back to now" no longer fits beside who counts, or the shared time beside the icons, both lines move above the icons and "Back to now" takes the left end of the icon row. That's from about 120%. Decide by the longest wording possible, so the layout never changes while time moves.
- The distance from now goes under your time when it no longer fits beside it, from about 160%.
- Rows get taller. When the list is longer than its space it scrolls, and its last 40 fade out to show there's more.
- **Settings:** a row's choices move under its name when they don't fit beside it, one to a line. The two times go one above the other.
- **Add and Edit:** same order, scrolling, with Add or Save always in place at the bottom. "Change" moves under the city's line, and the two times go one above the other.

## Today

**Header.** "You, Kuala Lumpur", then your time. **Tap your time to type another one:** it goes there when you press Done on the keyboard or leave the field, on the day being shown. 15:10, 15.10 and 1510 all work, as for awake hours; if it isn't a time, the last one comes back. While typing, a line 2 thick sits under it. On the 12-hour clock, tapping "am" or "pm" switches it. When the day being shown isn't today, the city becomes the date: "You, Wed 30 Dec". On the right, level with the bottom of the time: "Now", or the distance from now, such as "+6 h 25 min" or "−45 min". From 24 hours it drops the minutes: "+1 day 6 h". A hairline runs from the left edge and stops before the ruler.

**People.** One row each, 92 high: name, then time. Tapping a row opens Edit.

- Order: awake first, then asleep. Within each group, the furthest ahead in time comes first.
- After the name, one of these if it applies:

| Words | When |
|---|---|
| Lars, asleep | Outside their awake hours. The row is faded |
| Theo, just up | In the first hour after waking |
| Mum, bed soon | In the last hour before sleep |

- If their date differs from the one shown for you, add the weekday: "Priya, Tue", "Mum, asleep, Wed". Never "yesterday" or "tomorrow": once you've moved time, those words point at the wrong day.
- **The order stays put while time is moving** and settles once, when the ruler stops. Fading and words change as you go. Rows then slide to their new place in 400 ms with `cubic-bezier(.25, 1, .35, 1)`.

**Bottom left** has two lines.

*Who counts.* "Everyone" with a small arrow; tapping it opens the [Who's it for?](#whos-it-for) sheet. With only one person added it reads "You and Mum" and isn't a button.

*When they're all awake.* Underlined when tapping it takes you there.

| When | Text | Tap |
|---|---|---|
| The time shown is inside a shared stretch | All awake until 20:30 | Nothing |
| You've moved away, and they're all awake now | Awake now until 20:30 | Back to now |
| The next stretch starts today | Awake 19:30–20:30 | Goes there |
| It starts on another day | Awake Wed 19:30–20:30 | Goes there |
| None in the next 24 hours | No shared hours | Nothing |
| Nobody added | *(empty)* | |

- With one other person, "All" becomes "Both".
- Always look for the next stretch **from now**, never from the time on screen. Otherwise, scrolling past tonight's stretch would offer tomorrow's.
- A tap lands one hour into the stretch, or in its middle if it's shorter than two hours, on a quarter hour. The first minute is a poor time to call: somebody has just woken up.
- If they're all awake around the clock, leave out "until 20:30".
- If the text doesn't fit on one line beside the icons, it wraps onto a second; two lines fit the 44 height.

**Icons,** bottom right: Settings ([settings.svg](icons/settings.svg)), Share ([share.svg](icons/share.svg)) and Add ([add.svg](icons/add.svg)), each with a 44 × 44 touch target. They never move or change. Share is hidden only when nobody's been added.

Elsewhere: [back.svg](icons/back.svg), [choose.svg](icons/choose.svg) (the small arrow, drawn at 20) and [tick.svg](icons/tick.svg). All are 24 × 24 outlines with a 1.7 stroke and round ends, in the text colour.

**When you've moved away from now,** it has to be obvious, because this is a clock:

- A filled "Back to now" button appears under the ruler. Nothing else ever sits in that spot, so a double tap can't open something.
- The ruler marks the present with "Now".
- The time you moved to stays fixed while the minutes pass; the distance shrinks.
- If the app has been in the background for 5 minutes or more, it opens at now.

**12-hour clock.** Follows the phone unless changed in Settings. Numerals stay the same size. "am" or "pm" sits after them, level with the top of the digits. On the ruler, whole hours read "6 am" and anything between reads "6:15". Midnight is 12:00 am and noon is 12:00 pm. A stretch within one half of the day names it once: "7:30–8:30 pm", but "11:30 am–1:30 pm".

**GMT offsets.** For other people, the offset sits after the time, level with the bottom of the digits: "GMT+11", "GMT+5:30", "GMT−5". Yours goes on the end of the top line: "You, Kuala Lumpur, GMT+8". Offsets are for the time being shown, so they change when the clocks do. For someone asleep, "am", "pm" and the offset fade like their name, not like their time, because they're small.

**Show people by City** swaps the name for the city: "Melbourne", "Amsterdam, asleep". Someone saved without a name always shows as their city.

**First open.** "Who do you want to keep up with?" and an "Add someone" button where the list goes. No sign-up, no tour.

**One-time hint.** After the first person is added, three lines sit where "Back to now" will appear: "Drag or tap to move time, / or tap your own time to type it. / Thick lines: you're both awake." They go for good the first time you move time, either way.

## Who's it for?

Most people keep up with several groups who have nothing to do with each other. This sheet says who counts, and that one choice drives four things: the bottom lines on Today, the thick ticks on the ruler, the "all awake" times, and who's on the picture you share.

It slides up over Today, or over Share if opened there, and doesn't dim what's behind.

- **Today stays in use above it.** The ruler shrinks to fit the space and zooms out to 0.155 px per minute, about ten hours each way, so its thick lines change as you tick. It still moves time. "Back to now" is hidden until the sheet closes.
- A box for **Everyone**, then one for each person with their city beside the name. You always count, so you aren't listed.
- Under the list, the shared time updates as boxes are ticked: "All awake, 19:30–23:30", "All awake now, until 20:30", or "No shared hours".
- "You always count. A picture you share shows only the people chosen here."
- Changes count at once. **Done**, swiping down, tapping the handle and Back all close it and keep them.
- With nobody ticked, Done is hidden and the text reads "Choose at least one person". Closing it then brings back the choice you had before.
- With more people than fit, or larger text, it opens to full height and its list scrolls.

Rules:

- It starts as Everyone, and stays as you left it until you change it.
- People who aren't chosen stay on Today as normal; they just don't count.
- Someone you add later joins only if the choice is Everyone. Someone you remove drops out; if that leaves nobody, it goes back to Everyone.
- On Today the choice reads "You and Mum", "You, Lars and Theo", or "You and 3 others".

## The ruler

- 104 wide, from just under the header to above "Back to now". A 46 × 3 marker sits still at its centre and the ticks move behind it.
- Drag either way. Drag up to go later. Range: one day back to two days ahead.
- **Or tap it** to go straight to that spot, on the nearest quarter hour. A tap is under 350 ms and moves less than 6.
- **It changes gear with your speed.** Fast drags cover hours. Slow down without letting go and the ticks spread out until you're picking minutes.
- Ticks: up to 28 long and 1.2 thick, at 72% opacity. Hours are full length, half hours 74%, quarters 56%, the rest 40%.
- Times when everyone who counts is awake are drawn 3 thick at full opacity.
- "Now" marks the present once you've moved away. It replaces any label within 15 of it, and hides within 16 of the marker.
- Ticks and labels fade towards both ends: `1 − q⁴`, where `q` is the distance from the centre as a share of half the height.

| Setting | Value |
|---|---|
| Scale at rest | 0.5 px per minute |
| Fastest | 0.34 px per minute |
| Slowest | 5.5 px per minute |
| Speed range | Fastest at 0.62 px/ms and above, slowest at 0.07 px/ms and below; mixed logarithmically between |
| Tick every | The first of 1, 5, 10, 15, 30, 60 minutes that leaves at least 4.6 px |
| Label every | The first of 5, 10, 15, 60, 180, 360 minutes that leaves at least 50 px |

"Back to now", a tap on the ruler and the bottom line all glide to their time in 900 ms, easing out. A typed time always jumps.

**With animations turned off,** they jump, a flick jumps to where it would have stopped, and the background waits until the ruler stops, then fades to its new colour.

**With a keyboard,** Up and Right go 15 minutes later, Down and Left 15 minutes earlier, and Page Up and Page Down an hour. **With a mouse,** drag it as with a finger. One notch of the wheel is an hour, landing on a quarter hour, and down is later; a slow trackpad stays on the minute.

**With a screen reader** it's "Move time", and each swipe up or down is 15 minutes. Typing your own time does the same job without it.

It isn't drawn when it would be shorter than 64, which happens above a tall "Who's it for?".

Two things the canvas can't show, to add when building:

- **Fling:** a quick flick carries on and settles on a quarter hour. A slow release stays on the exact minute.
- **Haptics:** a light tick for each tick passed, and a firmer one on entering or leaving a time when they're all awake.

## Add and Edit

One screen for both, flat like Today. Everything you can type in has a thin line under it, which thickens from 1 to 2 while you type. Name, City and Usually awake start 92 apart, so the screen reads as one steady list.

1. **Name, optional.** Hint: "Mum, Theo or Aya". Left empty, they go by their city. The hints name people, not groups, because groups don't wake up or fall asleep.
2. **City.** Hint: "City, country or UTC+8". Popular cities are listed before you type, each with its country and the time there now. Your own city isn't in that list, but search still finds it. Once picked, the list gives way to the city, an underlined "Change", and "City, 16:05 there now" as the label. Tapping anywhere on the row changes it too.
3. **Usually awake.** Already filled in with 7:00 to 23:00, so it can be skipped. A line runs across the day from 3:00 to 3:00. The hours they're awake are a bar on it, in the day's Marigold colours; the hours they sleep are just the line. Drag either end, in steps of 15 minutes, or **tap a time and type it** to the minute: 6:45, 6.45 and 645 all work. If what's typed isn't a time, the last good one comes back. On the 12-hour clock, tapping "am" or "pm" switches it. Hours can run past midnight.
4. **Add** (or **Save**) appears as soon as there's a city.

City search matches part of a name, a country or a UTC offset, and ignores accents and capitals. With no match: "No match. Try the nearest big city, or an offset such as UTC+8."

Edit is titled with the person's name and has **Remove Mum** under the awake hours, well away from Save. It isn't at the top right, where iPhone apps put Done. It's hidden while you're choosing a city, because the list needs the space. Removing takes one tap: you go back to Today, and the bottom lines read "Mum removed" and **Undo**. The icons stay where they are.

**Undo has no timer.** It stays until you move time, open anything else, or leave the app for 5 minutes.

These screens take their colour from the current time.

## Settings

| Setting | Choices | Default |
|---|---|---|
| You're usually awake | The same bar and times as Add | 7:00 to 23:00 |
| Clock | System, 24-hour, 12-hour | System: whatever the phone or browser uses (the app today always starts at 24-hour) |
| Show people by | Name, City | Name (the app today defaults to place) |
| Show GMT offset | A switch | Off |
| Theme | System, Light, Dark | System |

It's laid out like Add, straight on the background. The chosen option is a filled pill, coloured like a main button; the others are plain, slightly faded text. The switch fills the same way when it's on. Tapping anywhere on the GMT row flips it.

Below, after a gap: Send feedback, Privacy policy, Rate Twilight, Source code. The version and developer are at the bottom. This replaces the App Info screen.

## Share

Opens for whatever time is showing, including now. The line under the title says who's on the card and opens [Who's it for?](#whos-it-for), so nobody is shared by accident.

A card in that time's Marigold colour lists the date, your time and city, then each **chosen** person with their city and time, and "Everyone's awake" when that's true of them. If someone's date differs from the card's, their weekday goes before the time: "Tue 23:30".

**Share picture** sends the card; **Copy as text** copies the same details and then reads "Copied". The copied text names only the chosen people too. The screen around the card is `#1D2340` in both themes, with a thin line round the card so it still shows at night.

- **The Share icon** appears once someone has been added.
- A time you moved to stays put, however long the screen is open. Shared from now, the card keeps up with the present.
- The card always gives a name and a city, whatever "Show people by" says, because the person reading it may not know who's where. People keep the order they have on Today.
- "Everyone's awake" includes you.
- The picture's file name is the date and time, `twilight-2026-12-29-2030.png`, and never a name.
- On the web, sharing opens the browser's share menu where there is one, and downloads the picture where there isn't. The address keeps the time, so Back and refresh work: `#share/2026-12-29T12:30:00Z`. It says nothing about who's on the card.

## Widgets

Each takes its colour from your daylight. Tapping one opens Today.

**You can pick who's on each widget,** in every size. Until you do, it shows people in the usual order. This is separate from who counts in the app.

- **Large:** you and up to five people.
- **Wide:** you and two people.
- **Small:** one person, with "Awake until 23:30", "Asleep until 6:30" or "Always awake".

**On Android,** the picker is "Who's on this widget?". You get to it from the widget itself: press and hold, then the pencil or "Settings", depending on the phone. It isn't asked when you add one, so a widget is useful straight away. Once a widget has as many people as fit, the other boxes are faint until you untick someone.

- **Times are always right,** because the phone runs them. Colour, order and "asleep" follow within about 10 minutes, or as soon as you turn the screen on.
- **The font is the phone's own.** Widgets can't use Red Hat Display.
- **The colour jumps** from coral to navy in the evening and back in the morning, instead of passing through plum, because a widget would stay on it for a while.
- **Before anyone's been added,** each shows your own time. The small one says "Add someone".
- **If someone on a widget is removed,** they leave it. With nobody left, it goes back to the usual order.
- **Tapping one** goes to Today from anywhere in Twilight, except a half-filled Add or Edit, which stays open.
- There's no weekday and no GMT offset, whatever Settings says: there isn't room.

**iPhone styles.** iPhones can show a widget as Dark, Tinted or Clear, and remove its background when the phone stands on its charger. The daylight colour is lost in all but the normal style, so nothing may depend on it: "asleep" and "awake until" are always written out. Dark follows Dark 1, with the accent only in your own time. For Tinted and Clear, supply plain text on no background and let the system colour it.

## Large screens

At 800 × 720 your time is 132, people are in two columns at 60 that leave the middle clear for the fold, and the ruler runs from the top to just above "Back to now". On a smaller window your time shrinks to fit. Once it's under 108, people go back to 50. A window with no fold and room for three columns or more makes them all the same width.

- **Half open like a book:** as unfolded, with the columns either side of the fold.
- **Half open on a table:** your time, the people and the ruler stand up in the top half. Who counts, the icons and "Back to now" lie in the bottom half.
- **A phone on its side:** your time and the bottom lines on the left; people on the right, starting level with "You"; then the ruler.
- **Settings, Add and Edit** are up to 480 wide, at the left under your time, and never cross the fold. "Discard changes?" keeps to the same side, or to the top half on a table.
- **"Who's it for?"** is a panel 400 wide at the bottom left, so the ruler stays full height. On a phone on its side or a half-folded book it keeps to its own half, so it never covers people's names. On a table it stays in the bottom half.
- **"Back to now"** sits on the last line, right of the icons.
- **The one-time hint** goes at the end of the list.
- On a short screen, such as an iPhone Duo on its side, "Remove Mum" moves up to 8 under the awake hours, or it would be just out of sight.

On an iPhone on its side, the ruler reaches the corner that opens Control Center. The first drag from there moves time; a second one opens Control Center.

## Screen readers and keyboards

- A person is read as one button: "Priya, asleep, Thu, 5:02 am". "Asleep" is always said, never shown by fading alone.
- Your time is "Your time, 15:33", and awake hours are "Wakes up, 7:00 am". On the 12-hour clock, "am" or "pm" is a button of its own.
- Everything that can be tapped can be reached with Tab. An outline 2 thick, in the text colour, shows where you are. It appears only when you're using the keyboard.

## Positions

Measured from the edges of the 390 × 844 drawing, which allows 44 at the top for the status bar. On a real device, count from the bottom of its status bar, taking 44 off every top value. Bottom values count from the screen edge, but nothing sits closer than 8 to the navigation bar. On other widths, side margins stay the same and the space between them stretches.

**Today**

| Item | Position |
|---|---|
| Side margins | 28 |
| "You, Kuala Lumpur" | top 56 |
| Your time | top 78, line height 1; starts 3 further left, so the digit lines up with the text |
| "Now" or the distance | top 122, right 28 |
| Hairline | top 168, from the left edge to 104 from the right; 1 thick, 70% opacity |
| People | first row top 188, then every 92; name line height 1.2, time line height 1.1 |
| Space after a time | 8 before your "am" or "pm", 6 in the rows |
| Ruler | top 172 to bottom 138; 104 wide, against the right edge |
| Ruler ticks | end 28 from the right |
| Ruler labels | end 64 from the right; hidden within 16 of the marker |
| Ruler marker | 20 from the right, halfway down the ruler |
| "Back to now" | bottom 82, right 28, 44 high, 18 inside each end, corner radius 22 |
| One-time hint | bottom 82, right 28, three lines 20 apart, set to the right |
| Who counts | bottom 70, 44 high, text 5 from its bottom; arrow 2 after the text |
| When they're all awake | bottom 26, 44 high, text centred |
| Icons | bottom 26, ending 18 from the right, 4 between |
| First-open question | top 200, 230 wide, line height 1.15 |
| "Add someone" button | top 326, 52 high, 24 inside each end, corner radius 26 |

*With larger text,* stack from the bottom edge up: icons and "Back to now" at 26; the shared time 4 above them; who counts straight above that; then 8 clear before the list and ruler, or 26 once the list scrolls. Each line is as tall as its text, and at least 44. A row is its name, its time, and 16.

**Add and Edit**

| Item | Position |
|---|---|
| Back | top 44, left 18, 44 × 44 |
| Title | top 100 |
| Name | label top 168; line at 230 |
| City | label top 260; line at 322 |
| Each field | label 18 high, then 44 for the text; the line is 1 thick at 70% opacity, full strength and 2 thick while typing |
| City list | top 334, rows 60 high; city 17, country 14, time 26 |
| "Usually awake" | label top 352; bar top 388, 40 high |
| Wakes up, Goes to sleep | label top 450, one at each side; each time is a field 116 wide and 50 high |
| Remove (Edit only) | top 568, left 28, 44 high |
| Add or Save | bottom 28, 28 from both sides, 56 high, corner radius 28 |

The awake bar has square corners and a line 1 thick along its top and bottom, so its yellow middle doesn't vanish into the background at midday. At each end is a handle 3 wide, 8 taller than the bar at top and bottom, with a touch area 44 wide. The line across the sleeping hours runs through the bar's middle. All these lines are the text colour at 70%, except the handles, which are full strength.

**Settings**

| Item | Position |
|---|---|
| Back and title | as in Add |
| "You're usually awake" | label top 168; bar top 204, 40 high, drawn as in Add |
| Wake up, Go to sleep | label top 266, one at each side; fields as in Add |
| Clock, Show people by, Show GMT offset, Theme | tops 354, 406, 458, 510; each 52 high |
| Choices | touching, each with a touch area 48 high and 12 inside each end; the chosen one is a pill 32 high, corner radius 16. The last one's text ends 28 from the right, so its pill reaches 12 past that |
| Switch | 52 × 32, 2 line; its dot is 16 when off, 22 when on |
| Links | from top 590, each 44 high |
| Version | bottom 30, size 14 |

**Who's it for?** Measured from the top of the sheet, which is 472 high (top 372) with five people.

| Item | Position |
|---|---|
| Sheet | the background colour, with a 1 line round it at 70% opacity; top corners 28; no shadow |
| Handle | top 9, centred, 36 × 4; its touch area is 88 × 24 |
| Title | top 34, left 28 |
| Done | top 28, right 28, 44 high, 18 inside each end, corner radius 22 |
| Everyone | top 80, 44 high |
| Hairlines | tops 127 and 355, 28 in from both sides |
| People | first row top 131, then every 44; name and city 17, 8 apart |
| Boxes | 24 × 24, square, 1.7 line, right 28 |
| Shared time | top 368; words on the left at 17, time on the right at 34 |
| Explanation | top 412, size 15 |
| Ruler above it | top 172, ending 14 above the sheet |

**Share**

| Item | Position |
|---|---|
| Back and title | as in Add |
| Who's on it | top 144, 44 high |
| Card on screen | top 196, 334 × 400 with its line, 26 inside; time 88, text 17 |
| Card as sent | 480 × 600, 40 inside; time 128, text 22; exported at 3×, so 1440 × 1800 |
| Share picture, Copy as text | bottoms 92 and 28, 56 high, corner radius 28 |

*Unfolded, half folded or in landscape,* the title and buttons go on one side and the card on the other, clear of the fold. The card shrinks or grows to fit, between 0.7 and 1.3 times its size.

**Unfolded, 800 × 720**

| Item | Position |
|---|---|
| Left margin | 40 |
| "You, Kuala Lumpur" | top 48, size 18 |
| Your time | top 72 |
| "Now" or the distance | top 216, size 18, on the left |
| Hairline | top 268, 680 long |
| People | left 40 and 424, 260 wide; first row top 296, then every 112. Nothing in the list sits within 24 of the middle (400) |
| Ruler | top 40 to bottom 100 |
| "Back to now" | bottom 32, right 28; size 15, 12 inside each end |
| Bottom lines and icons | as on a phone, from left 40, 600 wide |

**Widgets:** 376 × 176, 376 × 96 and 176 × 176, corner radius 28, 20 inside top and bottom, 22 at the sides. Names 15, times 34; the small widget's time is 56. Android decides the final size, so treat these as proportions. When a time doesn't fit, it gets smaller; it's never cut off.

## Not drawn, but decided

These came up while writing the plan and were settled on screen during the build.

| Case | Decision |
|---|---|
| 12-hour clock on the share card | The same small "am" or "pm" after the time. In copied text, "8:30 pm" |
| Larger text on the share screen | The rules in "Larger text". The card itself never changes size, so what you see is what's sent |
| More people than fit on the share card | The card and the picture get taller; nobody is left off. The screen scrolls and the buttons stay put |
| Long names on the share card | Up to two lines, then cut with "…". The copied text always has them in full |
| 12-hour clock outside Today | Awake hours: the same small "am" or "pm" after the time. City list: "4:05 pm" on one line |
| Phones narrower than 360 | Everything fits at 360. Below that, or with larger system text, the distance goes under your time |
| More people than fit | The list scrolls between the header and the bottom line; the ruler stays put |
| Long names | One line, cut with "…"; "asleep", "just up", "bed soon" and the weekday always stay visible |
| One-time hint beside a long name, or with larger text | When it doesn't fit beside who counts, it goes to the end of the list, set to the left |
| Larger text on "Who's it for?" and first open | The rules in "Larger text" |
| 12-hour clock on widgets | The same small "am" or "pm" after the time, in the phone's own words, so it can be "PM" |
| Android widgets in dark mode | As the iPhone's Dark: near-black, with the accent in your own time. Follows the theme chosen in Twilight |
| Larger text on widgets | Names grow until "Theo, asleep" just fits. Times are already as large as they can be. If Twilight isn't running when the text size changes, this waits for the next refresh |
| Long names on widgets | Cut with "…"; "asleep" always stays visible |
| Going back from Add or Edit with changes | Ask "Discard changes?" only if something was changed. Tapping outside the question keeps editing |

## Not built yet

- **iPhone widgets,** as described under "Widgets".

## Left for later

Raised in the UX review and deliberately not part of this design yet.

- **Planning further ahead.** The ruler stops at two days, which is short for remote teams.
- **Long lists.** Nearly six people fit on a tall phone and fewer than four on a small one. Bigger groups may need a tighter list.
