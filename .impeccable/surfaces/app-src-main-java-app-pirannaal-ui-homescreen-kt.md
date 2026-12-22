---
version: 1
slug: "app-src-main-java-app-pirannaal-ui-homescreen-kt"
primary_target: "app/src/main/java/app/pirannaal/ui/HomeScreen.kt"
related_targets: ["app/src/main/java/app/pirannaal/ui"]
---

# Surface: Pirannaal app (calendar home and all screens)

Mode: Operate. Native Android (Compose, Material 3). Code-led build from the chosen sketch `.impeccable/mocks/decision/keynote.html` (dark) and `keynote-light.html`.
Audience: Malayali families incl. elders; primary jobs: react to reminders, plan ahead. Calendar is home. The owner uses dark mode most: dark is the lead scheme, light stays first-class.
Constraints: never clip or cover a day number; Malayalam date and star stay on every day (quiet, not removed); a marked day shows the person's first letter, no colour per person; survives font scale 1.3; 48dp targets; nothing half-cut under the bottom bar.
Replaces the "Mural pigments" world (verdigris shell, soot contours), retired as dated and unexplained to new users.

## Direction contract

THESIS: Today's celebration presented like a launch: a dark stage where only one thing is lit, a single colour tile with a giant numeral, and everything else is quiet graphite. It refuses both the grey Material calendar with pastel chips and the old outlined, pigment-everywhere look.

OWN-WORLD: Dark: true black #000000 ground, graphite tiles #1C1C1E, ink #F5F5F7, secondary #8E8E93, past #4A4A50, one colourway blue #2141B0 for the single solid tile per screen, light blue #6B87FF for pirannaal badges and Malayalam-month marks. Light: white ground, #F2F2F5 tiles, ink #1C1C1E; the plate is the colourway the person chose in Settings, used as-is (default #2141B0). Inter (opsz 32 for display) with tabular figures; Anek Malayalam for Malayalam script and, condensed, for the per-day date-and-star line. No outlines, no drop shadows: rank comes from the surface a thing sits on.

STORY: Open to this month: today inverted, initials on marked days, the Malayalam date under every day. The lit tile says who is celebrating today (or next) with one giant number and WhatsApp / Call. Tap a day or person for the reasoning; + adds someone.

FIRST VIEWPORT: Top bar: search and overflow as graphite circles (like the month arrows) beside + as a filled ink circle; "Today", when shown, is a graphite pill. The overflow menu is a tile-coloured sheet with 20dp corners and regular-weight items. "December 2026" in bold display type (year in tertiary grey), prev/next as graphite circles on the right; Malayalam month span and Kollam year below in grey. Weekday initials, pinned with the header (the grid scrolls and fades out under them). Borderless 7-column grid: numeral in a 36dp circle, condensed Malayalam day + star beneath, 17dp initial badge on the numeral's top-right (ink; blue for pirannaal; grey when past); today a full inversion disc; the first day of a Malayalam month labelled in caps above, in an 8dp lane that only that week gains (no fill on the cell), so the name never touches the week above. Bento: the colourway tile across the full width (giant count with its unit on the count's baseline / "Meera turns 27" / date on the left; WhatsApp over Call as equal pills in a column on the right, beside the words), then the next two as an equal pair of graphite tiles that are plainly second: count 30 (under half the lit 64) with a grey 14sp unit beside it, title 14 SemiBold, muted star · date. Four steps, never two at one size: count, unit, title, caption; the unit stays beside the count only while the count keeps four-fifths of its size, otherwise it drops under it. One rhythm in every tile: count, 10dp, title, date; no tile is stretched open by a neighbour (2026-12-22: side-by-side tiles of unequal content opened gaps of 134 / 13 / 42 dp). At font scale above 1.15 the pair becomes one full-width tile. Further dates as whole rows only. Material NavigationBar: Calendar / Upcoming / People. Signature move: the spec-numeral tile, one per screen. Motion: shared-axis horizontal month swipe; fade-through between tabs; numbers never animate decoratively.

FORM: Keynote (phone launch films: one thing lit at a time, giant numbers with small captions), position 3 on my ordered grounded list; seed:534d567d12893b91. Raises: today as a full inversion (ikeda-datamatics); one solid plate per screen (rw-timetable-slide-rack); layers, not lines (rw-manual-acetate-tab-board); every person the same fixed plate: initial, name, English date, star and Malayalam month, one note line (character-goods catalog); whole rows only (cassette j-card).

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Other screens
- Detail leads with the nearest day as a large count in ink under the name; the WhatsApp button is that screen's plate (no plate when there is no phone number).
- Upcoming is a list with no plate; past rows are dimmed, never struck through.
- Icons: Material outlined throughout; only the chosen navigation tab is filled.
- Colour carries state, not decoration. One solid plate per screen is the main thing (Home: the lit tile; Detail: WhatsApp; Add/Edit: Save). Chosen segments, chips and calls to action inside cards are an accent tint with accent labels (`chosenContainer()`). Nothing that is chosen or marked may be shown by grey alone.
- Year view: a marked day is a solid accent mark with a bold numeral (a disc for an English date, a rounded square for a pirannaal); other days are grey proportional digits; today is the ink disc.
- Launcher icon: a month of white dots on the plate blue, one day the white star diamond, standing in a small clearing (its four neighbours step back, the diagonals shrink). The status-bar icon is the same idea in five days of three weeks.

## Open decisions
- With no celebration today, the colour tile becomes NEXT (giant days count) and the graphite tile shows the one after.
