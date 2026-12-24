# Pirannaal · പിറന്നാൾ

A birthday and anniversary reminder app for Android that also works out each year's **pirannaal** — the
birthday by the Malayalam month and birth star (naal) — the way Kerala panchangams do. No more checking the
calendar every year for every relative.

<p>
<img src="docs/calendar.png" width="260" alt="Calendar with Malayalam dates and stars">
<img src="docs/calendar-malayalam.png" width="260" alt="Calendar with names in Malayalam">
<img src="docs/day.png" width="260" alt="A day with its Malayalam date, star and sunrise">
</p>

## Install

1. On your Android phone, open the [latest release](https://github.com/abhishekpb-sketch/pirannaal/releases/latest)
   and download **Pirannaal-x.y.z.apk**.
2. Open the downloaded file. If Android asks, allow your browser (or Files app) to *install unknown apps*, then tap
   **Install**.
3. Open Pirannaal and allow notifications so reminders can reach you.

Android 8.0 or newer. The app is free, has no ads and no account, and keeps everything on your phone.

### Updates

Every time you open the app it checks this page for a newer version. When one is out, tap **Update** — the first time,
Android will ask you to allow Pirannaal to install apps. Updates install over the old version and keep all your data.
You can also check by hand in **Settings → Check for updates**.

## What it does

- Year and month calendar with each person's initial; each day shows its Malayalam date and naal.
- Upcoming list, people list, search; swipe between Calendar, Upcoming and People.
- Birthdays, anniversaries and other yearly dates, with or without the birth year.
- **Pirannaal** for those who keep it (it's optional per person): give the Malayalam month and the star, or let the app
  suggest them from the date (and time) of birth.
- "How this date was worked out": the star's start and end times, sunrise, and which rule decided the day.
- Reminders on the day, days before or the night before: set once for everyone, and changed for anyone who needs
  their own. **WhatsApp** and **Call** buttons are right on the notification.
- Import from contacts, backup and restore (people, photos and settings), CSV and calendar (.ics) export, share, print, sync to the phone's calendar.
- English and Malayalam, light and dark.

## How the pirannaal is calculated

1. **The Malayalam month** begins on the day of the sankranti (the Sun entering a new sign) if it happens within the
   first three-fifths of the daytime; otherwise the next day.
2. **The star's day** is the day on which the birth star is running at sunrise and continues for at least
   6 nazhika (2 h 24 m) after it; if it ends sooner, the day before (when the star began) is taken.
3. **A star twice in one month:** the second is celebrated, unless the next month's sankranti falls during it — then
   the first.

Star and sankranti times come from tables computed from NASA JPL's DE440 ephemeris (1900–2149) with the Lahiri
ayanamsa; sunrise is calculated for the place you choose (Settings → Place for sunrise). Checked against every
pirannaal day printed in the Uthara masapanchangam (Kollam) for 11 months between 2021 and 2027: 295 of 297 match
exactly, and the other 2 are flagged in the app as *close calls*, where panchangams can differ by a day.

## For developers

Kotlin, Jetpack Compose, Material 3, Room. See [NOTES.md](NOTES.md) for the build, the code map and the release steps.
`tools/ephemeris/` regenerates the astronomy tables; `./gradlew :app:testDebugUnitTest` runs the accuracy tests.
