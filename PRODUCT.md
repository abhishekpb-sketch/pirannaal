# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Malayali families, starting with the owner and then friends and family (shared through GitHub for testing), and later the
general public. They keep track of the birthdays, anniversaries and pirannaals of the people they love so they can call,
wish, visit or make a temple offering on the right day. Users range from young adults to elders; some prefer Malayalam.

## Product Purpose
Remember every important date in one place, including the pirannaal (birth star, naal, in the Malayalam birth month),
whose English date changes every year. Success: nobody's pirannaal is missed or celebrated on the wrong day, and the user
never has to check a printed panchangam by hand.

## Positioning
The only birthday app that works out each year's pirannaal itself, using the same rules Kerala panchangams use
(Malayalam month from the sankranti, 6-nazhika rule, star-twice-in-a-month rule) and shows its reasoning, flagging the
rare "close call" days where printed calendars may differ.

## Operating Context
- Primary uses (confirmed): reacting to reminders (notification → open person → call/wish) and planning ahead
  (browse the coming weeks for visits, offerings, gifts).
- The calendar is the home screen; the upcoming list is secondary (confirmed).
- People compare dates against family panchangams and calendars such as Manorama / Mathrubhumi.
- Replaces Birthday Calendar (dev.cwolf.birthdaycalendar); parity with its features is required.

## Capabilities and Constraints
- Native Android, Kotlin + Jetpack Compose + Material 3. minSdk 26. Works fully offline; no INTERNET permission.
- Pirannaal engine: JPL DE440 tables 1900–2149, Lahiri ayanamsa, traditional sunrise at a user-chosen place.
- Events: birthday / anniversary / other; English date (year optional) and/or pirannaal (Malayalam month + star).
- Reminders, contacts import, backup/CSV/ICS export, share, print, phone-calendar sync, English + Malayalam UI.
- Will be published on GitHub for testers, later released publicly (Play Store policies will then apply).
- Undecided: app icon / final branding; whether extra features (widget, call buttons, sraddham…) are added.

## Brand Commitments
Name: Pirannaal (പിറന്നാൾ). Malayalam star and month names must be shown correctly in Malayalam script.

## Evidence on Hand
Validation against Uthara masapanchangam: 295 of 297 published pirannaal days match exactly; the other 2 are flagged
close calls (`app/src/test/resources/uthara_pirannaal.csv`). No testimonials, users or press exist; do not fabricate any.

## Product Principles
1. The date must be right, and when tradition is ambiguous, say so plainly instead of guessing silently.
2. The next celebration is always one glance away.
3. Respect the tradition: correct Malayalam terms and script, reasoning an elder would recognise.
4. Private by default: everything stays on the phone.

## Accessibility & Inclusion
Elders are among the users: text must survive large system font sizes, touch targets stay generous, and meaning never
relies on colour alone. Malayalam script needs room (taller glyphs, longer words).
