# Google Play listing

For version 2027.01 (18). Paste each part into the Play Console. The limits are Google's.

## App name (30)

```
Twilight - Timezone Tracker
```

## Short description (80)

```
See who's awake right now, and when everyone is. For people in other time zones.
```

## Full description (4000)

```
Who's awake right now? And when are you all?

Twilight shows the time for the people you care about, wherever they live. People who are awake come first, and people who are asleep are faded, so you know at a glance whether it's a good moment to call.

FIND A TIME
Drag the ruler to move through the day and watch everyone's time move with it. It goes hour by hour when you're quick, and down to the minute when you slow down. The times when you're all awake are marked, and one tap takes you to the next one.

CHOOSE WHO COUNTS
Planning a call with just two of them? Tick their names, and Twilight finds the hours that work for you three.

THEIR HOURS, NOT OFFICE HOURS
Night owl or early bird, set when each person is usually awake.

SHARE IT
Send a time as a picture or as text. Everyone sees it in their own city's time, and nobody needs the app. Only the people you choose are on it.

ON YOUR HOME SCREEN
Three widgets: one person, you and two people, or you and up to five. You pick who's on each.

THE COLOUR OF YOUR DAY
The screen follows your daylight: yellow by day, coral in the evening, navy at night. There's a dark theme too.

ALSO
• Search by city, country or offset, such as UTC+8
• 12- or 24-hour clock, and GMT offsets if you like them
• Made for phones, foldables and tablets
• Works with TalkBack and larger text
• No ads and no account
• Open source

The people you add stay on your phone, apart from your own phone's backup and what you share yourself.
```

## Release notes (500)

```
Twilight has been redesigned.

• People who are awake come first, and the screen follows your daylight
• A new ruler finds the hours when you're all awake
• Choose who counts, and set when each person is usually awake
• Share a time as a picture or text
• Home screen widgets

Everyone you've added is still here. Twilight now shows people by name and follows your phone's 12- or 24-hour clock, unless you chose otherwise before. You can change both in Settings.
```

## Images

Three [proposals](proposals), each with six screenshots and a feature graphic. The chosen one goes in `images/`.

They're made from captures of the real app, in `screenshots-source/captures`. To make them again, with the headless Chromium that
Playwright keeps, or another one in `CHROME_BIN`:

```bash
node store/google-play/screenshots-source/render.js a b c
```

The people are samples: you in Kuala Lumpur on Tuesday 12 January 2027, Mum in Melbourne (up until 23:30), Aya in Tokyo, Priya in
Bengaluru, Lars in Berlin and Theo in New York.

## Data safety form

Check these answers against the form, because Google changes the questions.

| Question | Answer | Why |
|---|---|---|
| Does the app collect or share data? | Yes | Crash reports go to Firebase Crashlytics |
| Which data? | Crash logs, diagnostics, and device or other IDs | What Crashlytics sends |
| What for? | App functionality or analytics (stability) | |
| Is it encrypted on the way? | Yes | |
| Names and cities people add | Not collected | They stay on the device. A shared picture goes where the user sends it |
