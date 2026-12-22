---
name: Pirannaal
description: A Malayali birthday and pirannaal calendar on a dark stage where one thing is lit at a time.
colors:
  ground-dark: "#000000"
  tile-dark: "#1C1C1E"
  tile-high-dark: "#2C2C2E"
  ink-dark: "#F5F5F7"
  muted-dark: "#8E8E93"
  faint-dark: "#4A4A50"
  bar-dark: "#0E0E10"
  ground-light: "#FFFFFF"
  tile-light: "#F2F2F5"
  tile-high-light: "#E5E5EA"
  ink-light: "#1C1C1E"
  muted-light: "#6E6E73"
  faint-light: "#B4B4BA"
  plate-blue: "#2141B0"
  plate-green: "#1B6B4A"
  plate-plum: "#8A2F7A"
  plate-red: "#B3361E"
typography:
  display:
    fontFamily: "Inter (opsz 32)"
    fontSize: "64sp / 48sp / 30sp"
    fontWeight: 700
  text:
    fontFamily: "Inter (opsz 14)"
    fontSize: "12.5–19sp"
    fontWeight: "400–600"
  malayalam:
    fontFamily: "Anek Malayalam (variable width and weight)"
---

# Design System: Pirannaal ("Keynote")

## Overview

A dark stage where one thing is lit at a time. Most people use the app in dark mode, so dark is designed
first: true black (OLED) ground, graphite tiles for everything that sits on it, and one solid colour plate
per screen for the thing that matters most (the next birthday on home, Save in the form). No outlines and
no drop shadows: rank comes from which surface a thing sits on and how large its type is.

Source of truth: `ui/theme/Theme.kt` (`Keynote`, `WorldColors`, typography), `ui/Motion.kt` (motion).

## Colours

- **Ground:** black in dark, white in light. **Tile / tile-high:** graphite steps for rows, cards, controls.
- **Ink, muted, faint:** primary text; secondary text (clears 4.5:1 on ground and tile); days gone by.
- **Plate:** the one lit tile per screen, in the colourway chosen in Settings → App colour
  (blue default, green, plum, red). **Accent:** the plate lifted halfway to white on black, used for
  people's days (a date or a star day) and chosen states. Malayalam-month marks are grey: they guide, and
  never outshine someone's day.
- Chosen states, marked dates and the main action always carry colour (`chosenContainer()` = tile tinted
  22% toward the accent in dark, 16% in light). Never grey them out for minimalism.
- A person has no colour of their own in the UI: a day is marked with their initial (the stored colour
  field is kept only for backups and imports).

## Typography

- English UI in **Inter** (variable; optical size 14 for text, 32 for the big numbers and titles), with
  tabular figures everywhere. A Malayalam UI is set in **Anek Malayalam** throughout; the per-day
  date-and-star line uses Anek at 78% width.
- Hierarchy by size first: the lit tile's count is `displayLarge` (64sp) with "days" in `headlineSmall`; a
  side tile's count drops to `headlineLarge` (30sp) with a muted unit, so the two never read as equals.
- The bundled Inter is trimmed to Latin and symbols (Greek and Cyrillic fall back to the system font).

## Layout & shapes

- Corners 8 / 12 / 18 / 24 / 28dp (`AppShapes`); panels 24dp, spotlight tiles 26dp, fields 16dp (`FieldShape`).
- Top-bar actions are 36dp graphite circles (search, menu, month arrows) beside the one ink add button.
- Touch targets at least 48dp (`minimumInteractiveComponentSize`). At 1.3× text the home tiles stack.

## Components (signature)

- **Day cell:** numeral with the Malayalam date and star beneath; the first day of a Malayalam month gets
  its month name, in grey, in a lane above the row, and its date line in a heavier weight. Someone's day is
  the year view's mark at full cell size (an accent disc for a date, an accent rounded square for a pirannaal,
  graphite once passed) with their initial in ink on its shoulder, drawn outside the cell's rounded clip and
  held inside the cell, so no letter is ever cut. Today is an ink disc, or an ink ring round a marked day.
- **Tabs:** Calendar, Upcoming (a party popper, `Celebration`: the tab holds anniversaries and other days,
  not only birthdays) and People; the chosen tab's icon is filled, the others outlined.
- **Spotlight tiles:** the next date on the plate across the full width: count, title and date on the left,
  WhatsApp over Call as a column of equal pills on the right, centred on them (under them above 115% text); the two after it as an equal graphite pair beneath. Every tile keeps one rhythm, count
  then 10dp then title then date, and is never stretched open by a neighbour (a pair shares the taller one's
  height; the slack falls below the date). Above 115% text the pair becomes one full-width tile.
- **Rows:** badge, name, date lines, and a narrow count column on the right: the number over its unit ("66" /
  "days"), as the tiles count, so names keep the row's width at every text size. "Today" stands alone. Within a
  week the number is in the accent, otherwise grey; TalkBack reads it as one phrase ("in 66 days").
- **Upcoming:** each month is one graphite tile of rows under a small heading (month in ink, year in grey, the
  Malayalam months after it), so months read as groups and a heading never outweighs the names. Days already
  passed this month fold into one quiet "Earlier this month" line with a count and a chevron (a search opens
  it). Lists fade out under the header edge instead of being cut by it (`fadeUnderTop`).
- **Widget:** the stage with the next day on the plate (count, whose day, when) and up to three rows; the app's
  colourway and day/night choice; tapping a day opens that person. Settings → Home screen widget places it.
- **Separators:** parts of a line are joined with a non-breaking space before the dot (`SEP`), so a wrapped line
  never starts with "·". Anniversaries read like birthdays: "Achan Amma's anniversary".
- **Year view:** marked days are solid accent discs (English date) or rounded squares (pirannaal only), with
  bold numerals; today is an ink disc, or an ink ring on a marked day.
- **Star diamond:** the pirannaal mark, cut out of whatever surface it sits on (`LocalSurface`).
- **Settings rows:** icon, title, value. A row without an icon in a list that has them keeps the icon's
  column empty (`inset`), so every title starts on one line. A switch row is one control (the row toggles,
  TalkBack reads its title and state); the switch only shows the state. Values shown alone start with a
  capital ("Traditional sunrise").
- **Choice dialogs:** the options are one grouped list: 3dp apart, round outer corners, tight inner ones.
- **Search:** one graphite pill (`SearchField`) everywhere, its hint always one line.
- **Reading pages** (How it's worked out, Privacy): paragraphs 16dp apart, bold section leads, bullets hung
  so wrapped lines start under the words. Times never break before "am"/"pm".

## Malayalam calendar switch

- Settings → Malayalam calendar is the master switch for everything Malayalam: the date-and-star line and
  month marks on the calendar, pirannaals in every list, reminder and export, the pirannaal part of the
  form and of a person's page, and the pirannaal settings (which unfold under the switch). Off, the app is
  a plain birthday calendar: rows are shorter, words like "stars" and "pirannaal" leave the copy, and a
  pirannaal saved meanwhile is kept, unseen. An install already in use starts with it on; a new one only in
  a Malayalam phone.

## Motion

- Routine changes 150–250 ms; screens slide 10% and fade (280 ms, emphasized decelerate).
- **Add button → form** is the one authored moment: the ink button grows into a graphite card over a
  dimming home and becomes the form's ground near full size (420 ms, emphasized); on Back or Save it shrinks
  back into the button (340 ms, standard easing). The button's colour veils the form instead of the form
  fading itself, and colour follows size, not time, so nothing flashes however the motion is interrupted.
- Performance rules: home is never torn down under other screens (`HomeLayer`); whatever holds still under
  a moving surface is drawn once into a layer; data a screen needs is ready with its first frame. The year
  view draws each month's numbers on one canvas from numerals laid out once; back from it, the month is
  built over two frames while its fade has not yet begun.
- On someone's day, confetti bursts out of their lit tile on the Calendar tab: once that day, the first time
  the tile is in view with the app open, never under "Remove animations". No haptics, no press effects
  beyond the ripple.
- Compose follows the system "Remove animations" setting.

## Do / Don't

- Do keep one lit plate per screen; do put colour on chosen states, marked dates and the main action.
- Don't add outlines, shadows on dark, per-person colours, or a second plate competing for attention.
