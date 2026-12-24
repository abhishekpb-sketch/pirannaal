# Pirannaal — build notes

Birthday / anniversary reminder app for Android that also works out each year's **pirannaal**
(birth star in the Malayalam birth month), with feature parity to *Birthday Calendar* (dev.cwolf.birthdaycalendar).

## Build & install

```
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
gradlew :app:testDebugUnitTest     # 14 laptop tests incl. 297 published panchangam days
gradlew :app:assembleRelease       # -> %USERPROFILE%\AndroidBuilds\pirannaal\app\outputs\apk\release\app-release.apk
gradlew :app:installRelease        # needs the phone connected (adb)
```

- Same toolchain as SpendPilot: AGP 9.5.2, Kotlin 2.4.21, KSP 2.3.14, Compose BOM 2026.11.01, Room 2.8.5,
  Gradle 9.9.2 (official download URL in the wrapper). Build output goes to `%USERPROFILE%\AndroidBuilds\pirannaal` (outside OneDrive).
- **Signing key:** `keystore/pirannaal.jks`, password in `keystore.properties` (both git-ignored). Every update must be
  signed with it or Android refuses to install over the old version (= data loss). Never delete them.
- minSdk 26, targetSdk 36, compileSdk 37.2. INTERNET is used only for the update check / download.

## Releasing a new version (friends and family get it automatically)

1. Bump `versionCode` (+1) and `versionName` (e.g. 1.2.0) in `app/build.gradle.kts`.
2. `gradlew :app:testDebugUnitTest :app:assembleRelease`
3. Copy the APK to a file named `Pirannaal-1.2.0.apk`, then
   `gh release create v1.2.0 Pirannaal-1.2.0.apk --title "Pirannaal 1.2.0" --notes "what changed"`
   (the asset must end in `.apk`; the tag is `v` + versionName). A `#name` suffix on the path only sets
   the display label: the file itself would still be called app-release.apk.
4. Every installed copy checks `api.github.com/repos/abhishekpb-sketch/pirannaal/releases/latest` when opened
   (at most every 15 min), shows "Update available", downloads the APK and opens Android's installer.
   Updates only install if signed with `keystore/pirannaal.jks` — keep it and `keystore.properties` safe (not in git).

## Map of the code

```
app/src/main/assets/          nakshatra.bin, sankranti.bin — JPL DE440 tables 1900–2149 (385 KB)
app/src/main/java/app/pirannaal/
  astro/   EphemerisTables (reads tables), SunCalc (sunrise), Malayalam (names), PirannaalEngine (the rules)
  domain/  Occurrences (events -> dated occurrences, ages, ordinals), Zodiac
  data/    Room Event table, Settings (SharedPreferences), Places, Photos (people's pictures, files)
  notify/  Daily alarm -> notifications, boot receiver
  io/      JSON backup, CSV, .ics, contacts import, screenshot import (ShotImport/ShotReader), phone-calendar
           sync, share text, print HTML
  ui/      Compose screens (Home = year grid + upcoming list, Detail, Edit, Settings…)
tools/ephemeris/  generate_tables.py (regenerates the assets), parse_uthara.py (builds test fixtures)
```

## How pirannaal is computed (PirannaalEngine)

1. **Malayalam month** starts on the sankranti day if the sankranti is before sunrise + 3/5 of daytime, else next day.
2. **Day of a star occurrence:** the last day whose sunrise falls inside the star; it counts if the star lasts
   ≥ 6 nazhika (144 min) after that sunrise, else the day before. A star seeing no sunrise belongs to the day it began.
3. **Twice in a month:** the second, unless the next month's sankranti falls inside the second star → the first.
4. **Close calls:** the result is recomputed with the other conventions (1/10-of-star rule, visible sunrise); any
   disagreement, or a margin under 10 min, is shown as a "close call" with the alternative date.

Conventions verified against Uthara masapanchangam (Kollam): Lahiri ayanamsa (star times within ~20 s),
**traditional sunrise = Sun's centre on the true horizon, no refraction** (within ~10 s; visible sunrise is ~3.5 min earlier).

Sources: Malayala Manorama 2019-02-23, Kalakaumudi 2018-07-03, Neram Online 2019-11-21 (rules);
uthara.in/masapanchangam + Wayback snapshots (test data).

## Accuracy evidence (unit tests)

- `UtharaArchiveTest`: every pirannaal day Uthara printed for 11 months (2021–2027) — **295/297 exact**, the other 2
  flagged as close calls naming Uthara's date (Pooram Dec 2026, Pooradam Jan 2027: both 4-minute margins), 0 unexplained.
- `PirannaalEngineTest`: star end times, sunrise times, month starts (incl. Kerala Tourism 2024 list), twice-in-month
  and sankranti-touch cases, every star × month × year for 248 years.

## Decisions & open points

- Default place Kochi; user can pick any Kerala district, Gulf/abroad cities, GPS, or coordinates.
- Reminders: each person follows the setting for everyone (Settings → Reminders) or has their own set of "leads"
  (`Event.reminders`, see `domain/ReminderPlan.kt`): days before at the reminder time (0, 1, 2, 7, 14) and/or
  1 or 2 hours before midnight the night before, for midnight wishes. 3 and 30 days were dropped on 2026-12-19
  (user: too many choices); stored 3/30 are read as 2/14 (`Lead.normalize`). On the form it is one collapsed row
  ("Reminders · On the day · 1 day before") that opens to checkboxes; ticking none means off (`notify = false`).
  "Same as everyone" there puts a person back on the shared setting (`reminders = null`). Since 1.6.0 a person's own
  set stays their own even when it equals the shared one (before, it was stored as null and moved with it).
- Pirannaal from the date of birth (user, 2026-12-19): the month is filled in when the date settles it, and only
  then. On the day a Malayalam month begins, a birth before sunrise is still in the old month, so without a birth
  time both months are offered and neither is chosen (`PirannaalEngine.birthMonths`). The star is filled in the
  same way when only one star ran that day or the birth time is known; otherwise the day's stars are offered.
  Filled-in values never replace a hand-picked one (except when a birth time is added) and are taken back if the
  date changes so it no longer settles them. The days-before ones use one daily
  `setExactAndAllowWhileIdle` alarm (SpendPilot measured OnePlus stretching these by up to ~1 h; fine for them).
  The night-before ones use `setAlarmClock`, armed only for the next two nights that have one, because a late midnight
  reminder is useless; the status bar shows the alarm icon on those evenings only.
- The original app's paid features (share, export, print, sync) are all included free. "Sync" writes to a phone
  calendar (e.g. Google Calendar) rather than a cloud account of our own.
- Design world "Keynote" (DESIGN.md, PRODUCT.md, .impeccable/): chosen by the user on 2026-12-22, replacing
  "Mural pigments" (2026-12-08). Dark first: black stage, graphite tiles, one lit plate per screen.
- 1.1.0 (2026-12-08): bottom-right + button, swipe between tabs, pirannaal optional per person, phone number with
  WhatsApp / call / message (also on reminders), collapsible next pirannaals, warmer dark theme, GitHub update checker.
- 1.2.0 (2026-12-19): per-person reminders incl. a week or two ahead and the night before (simple checkbox
  list); month (and star, when certain) filled in from the date of birth; the add button opens
  into the form (container transform); faster start (tables read in one go on a background thread, off-screen pages
  built after the first frame), cached month grids, lighter list rows. DB v3 adds `reminders` (migration 2→3).
- 1.3.0 (2026-12-22): Keynote redesign (new look, new icon, Inter + Anek variable fonts), clearer year view and
  month starts, colour on chosen states; home stays composed under every other screen (`HomeLayer`), so Back
  never rebuilds it; the add form is drawn over home instead of being a destination; layers hold still content
  during motion; Detail's dates computed with the page. APK 3.5 → 3.0 MB (English + Malayalam strings only,
  Inter trimmed to Latin and symbols).
- Photos and screenshot import (user, 2026-12-22). A person's photo is picked from the gallery only (the photo
  picker, so no permission; WhatsApp/Instagram pictures aren't readable by other apps, and contact photos were
  declined). Stored as files, not in the DB: `filesDir/photos/<id>.jpg` (512 px square) and `<id>_s.jpg`
  (192 px, lists); pruned when a person is deleted for good. Screenshot
  import is for people moving from the "Birthdays" app (export is paid there; its list has no years): on-device
  ML Kit text recognition through Play services (model fetched on first use, APK +0.4 MB), then
  `ShotImport.parse` reads "<name>'s 1st birthday" / "on Saturday, Feb 27" rows (tested in `ShotImportTest`);
  everything goes through the same tick-list as contacts, with people already in the app left unticked.
- Backup file (1.6.1): still `format: 1` JSON, readable by older versions, which ignore what they don't know. Each
  person may carry `photo` (the 512 px JPEG in Base64) and the file a `settings` object (`DataIO.settingsToJson`; a new
  setting must be added there and in `settingsFromJson`). Left out on purpose: the calendar chosen for syncing
  (its id means nothing on another phone). Importing asks before replacing the phone's settings, and gives people
  already in the app the file's photo when they have none. Share → Backup file has photos but no settings, because
  it usually goes to someone else and the settings can hold the user's exact location.
- Debug builds include `DebugReceiver` (src/debug) to seed/remove demo people: never ships in release.
  OnePlus Phone Manager flags debug installs as a "risk"; release installs are not flagged.
- Still proposals awaiting approval: today's panchangam card, milestones (Shashtipoorthi, Sathabhishekam),
  family sharing, wish templates, "wished" check-off, tithi dates.

## To do (approved by the user, 2026-12-08)

- [x] Call / WhatsApp buttons on the reminder and on the person's page (done in 1.1.0; also Message on the page).
- [x] Home-screen widget with the next few dates (birthdays, anniversaries, pirannaals; tap opens the person; done in 1.5.0).
- [ ] Death anniversaries by star (sraddham): a new kind, observed on the birth-star-style naal of the death in its
      Malayalam month, but when the star comes twice in the month the FIRST occurrence is taken (opposite of
      pirannaal), still with the 6-nazhika check (source: Uthara masapanchangam note). Needs its own rule in
      PirannaalEngine (TwiceRule for sraddham), wording ("Achan's sraddham"), and tests against Uthara's
      "ശ്രാദ്ധം" lines, which the archived pages also list per day.
