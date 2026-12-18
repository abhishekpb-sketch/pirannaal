---
name: Pirannaal
description: A Malayali birthday and pirannaal calendar painted in the five Kerala mural pigments.
colors:
  verdigris: "#1E4D33"
  red-ochre: "#B4381F"
  turmeric: "#DFA32A"
  turmeric-ink: "#9A6A00"
  soot: "#161311"
  lime-white: "#F2F0EA"
  neelam: "#23395B"
  panel-white: "#FFFFFF"
  on-shell-muted: "#BFD3C5"
  muted-ink: "#6E685F"
  on-surface-variant: "#5B564E"
  outline-variant: "#D9D4C9"
  ochre-container: "#F6DDD3"
  turmeric-container: "#F8E6B8"
  on-turmeric-container: "#3F2C00"
  dark-ground: "#131110"
  dark-panel: "#1C1A18"
  dark-contour: "#0B0A09"
  ground-contour-dark: "#D9D1C3B3"
  dark-ink: "#ECE8DF"
  ochre-ink-dark: "#E5785D"
typography:
  display:
    fontFamily: "Anek Malayalam"
    fontSize: "36sp"
    fontWeight: 700
    lineHeight: "40sp"
    letterSpacing: "-0.8sp"
    fontFeature: "tnum"
  headline:
    fontFamily: "Anek Malayalam"
    fontSize: "28sp"
    fontWeight: 700
    lineHeight: "34sp"
    letterSpacing: "-0.4sp"
    fontFeature: "tnum"
  title:
    fontFamily: "Anek Malayalam"
    fontSize: "21sp"
    fontWeight: 600
    lineHeight: "27sp"
    fontFeature: "tnum"
  title-medium:
    fontFamily: "Anek Malayalam"
    fontSize: "16sp"
    fontWeight: 600
    lineHeight: "22sp"
    fontFeature: "tnum"
  body:
    fontFamily: "Anek Malayalam"
    fontSize: "16sp"
    fontWeight: 400
    lineHeight: "23sp"
    fontFeature: "tnum"
  body-medium:
    fontFamily: "Anek Malayalam"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "20sp"
    fontFeature: "tnum"
  label:
    fontFamily: "Anek Malayalam"
    fontSize: "12sp"
    fontWeight: 600
    lineHeight: "16sp"
    letterSpacing: "0.3sp"
    fontFeature: "tnum"
rounded:
  xs: "6dp"
  sm: "10dp"
  row: "12dp"
  button: "14dp"
  panel: "20dp"
  xl: "28dp"
  full: "9999dp"
spacing:
  xxs: "4dp"
  xs: "8dp"
  sm: "10dp"
  md: "14dp"
  lg: "18dp"
  xl: "20dp"
  xxl: "24dp"
components:
  shell-bar:
    backgroundColor: "{colors.verdigris}"
    textColor: "{colors.lime-white}"
    height: "64dp"
  nav-bar:
    backgroundColor: "{colors.verdigris}"
    textColor: "{colors.on-shell-muted}"
  nav-item-selected:
    backgroundColor: "{colors.turmeric}"
    textColor: "{colors.soot}"
    rounded: "{rounded.full}"
  button-add:
    backgroundColor: "{colors.red-ochre}"
    textColor: "{colors.panel-white}"
    rounded: "{rounded.button}"
    height: "40dp"
    padding: "0 16dp 0 12dp"
  panel:
    backgroundColor: "{colors.panel-white}"
    rounded: "{rounded.panel}"
    padding: "18dp"
  panel-dark:
    backgroundColor: "{colors.dark-panel}"
    rounded: "{rounded.panel}"
    padding: "18dp"
  day-today:
    backgroundColor: "{colors.red-ochre}"
    textColor: "{colors.panel-white}"
    rounded: "{rounded.full}"
    size: "38dp"
  event-badge:
    rounded: "{rounded.full}"
    textColor: "{colors.lime-white}"
    size: "42dp"
  close-call-chip:
    backgroundColor: "{colors.turmeric-container}"
    textColor: "{colors.on-turmeric-container}"
    typography: "{typography.label}"
    rounded: "{rounded.xs}"
    padding: "2dp 6dp"
  list-row:
    rounded: "{rounded.row}"
    height: "64dp"
    padding: "10dp 0"
---

# Design System: Pirannaal

## Overview

**Creative North Star: "Mural Pigments"**

A working calendar painted in the five Kerala temple-mural pigments (panchavarna). Every pigment has a job and keeps it: verdigris green owns the shell, red ochre marks today, Sundays and the one primary action, turmeric marks star days and Malayalam-month lines, soot is the ink and the contour that holds every coloured mark, and lime-white is the ground the calendar is painted on. Colour is never ambient decoration; if a pigment appears, it is saying something about a date.

The screen is dense but calm: a heavy green header carrying the English month at display size with the Malayalam month span and Kollam year beneath it in turmeric, a lime-white month grid, and white panels with hairline edges below. A single type family, Anek Malayalam, carries both scripts, with tabular figures everywhere so dates align. Rank comes from weight and case before size. Dark mode keeps the world: the ground turns to soot, the shell deepens, and the pigments stay recognisably the same.

The world explicitly refuses the category default: a grey Material calendar with pastel event chips and a balloon icon.

**Key Characteristics:**
- Pigments carry meaning; each colour has one job.
- A soot contour (1.2 to 2dp) holds every coloured mark: badges, rings, diamonds, swatches, the Add button.
- Dates are circled, never covered: rings sit around the numeral and never hide it.
- One family (Anek Malayalam) for English and Malayalam, tabular figures throughout.
- Flat, tonal depth: green shell, lime ground, white panels with hairlines.

## Colors

Five mineral and plant pigments on a warm lime-white ground, plus neelam indigo as an alternative shell.

### Primary
- **Verdigris Green** (verdigris): the shell. Status-bar header, secondary-screen top bars, the bottom navigation bar, and Material `primary` (uppercase section heads, setting icons). The user may swap the shell for Neelam Indigo, deep red ochre (#8E2A17) or soot (#2B2724) in Settings; in dark mode the chosen shell is mixed 35% toward black.

### Secondary
- **Red Ochre** (red-ochre): today's filled disc, Sunday numerals and weekday label, the "in N days" count when within a week, the Add button in every tab header, and errors. On a dark ground, text uses the lightened Ochre Ink (ochre-ink-dark); fills always use the true pigment.
- **Ochre Wash** (ochre-container): secondary container and error container.

### Tertiary
- **Turmeric** (turmeric): star-day (pirannaal) diamonds, the selected bottom-nav indicator, the shell subtitle (Malayalam month span and year), and the shell accent. Fills always use this bright pigment.
- **Turmeric Ink** (turmeric-ink): turmeric for text and lines on the light ground (the Malayalam-month line and its label, guide-word month heads). In dark mode turmeric ink is the bright pigment itself.
- **Turmeric Wash** (turmeric-container / on-turmeric-container): the close-call chip and informational tip panels.

### Neutral
- **Lime White** (lime-white): the ground (background and surface) and ink on the shell.
- **Soot** (soot): body ink, the contour around every coloured mark, and the selected nav icon. Marks sitting on a pigment (badges, star diamond, Add button) keep the soot contour in both modes (dark-contour in dark).
- **Ground Contour** (soot in light; ground-contour-dark, #D9D1C3 at 70%, in dark): the hairlines around rings drawn directly on the ground (month-grid day rings, year-view mini-month rings), so they stay visible on the soot ground.
- **Panel White** (panel-white): panels on the ground; dark-panel in dark mode.
- **Muted Ink** (muted-ink): Malayalam day + naal labels in grid cells (#9D978D in dark).
- **Stone** (on-surface-variant): secondary text, detail lines.
- **Hairline** (outline-variant): panel edges and list dividers (1dp).
- **Pale Leaf** (on-shell-muted): unselected nav items and secondary icons on the shell (computed as the shell mixed 68% toward white).
- **Dark Ground / Dark Ink** (dark-ground / dark-ink): dark-mode background and text.

### Person pigments
People are coloured from a fixed set of twelve mural-compatible pigments: #B4381F, #D9822B, #C99A1E, #5E8C31, #1F7A5C, #2D7F8C, #2F5FA7, #5146A0, #8A3E8F, #C2456B, #8C5A2B, #5D6B73. Initials on them use soot on light pigments and near-lime (#F7F5EF) on dark ones.

### Named Rules
**The One Job Rule.** Each pigment does one job. Green is shell, red ochre is today / Sunday / the main action, turmeric is star days and Malayalam-month marks. Never use red ochre or turmeric as general decoration.

**The Contour Rule.** Every coloured mark sits inside a contour: 2dp on badges 40dp and up, 1.5dp below that and on the Add button, 1.2dp hairlines either side of a day ring, about 13% of the width on a star diamond. Marks on a pigment use the soot contour; rings drawn on the ground use the ground contour. A pigment without its contour is unfinished.

**The Fill vs Ink Rule.** Fills use the true pigment; text on the ground uses the ink variant that clears contrast (turmeric-ink on light, ochre-ink-dark on dark).

## Typography

**Display Font:** Anek Malayalam (static weights 400, 500, 600, 700, 800; OFL)
**Body Font:** Anek Malayalam
**Label Font:** Anek Malayalam

**Character:** One family for both scripts, so English numerals and Malayalam month and star names sit on the same rhythm. Every style sets tabular figures (`tnum`) so dates line up in columns.

### Hierarchy
- **Display** (700, 36sp / 40sp, -0.8sp): the month title in the calendar shell; auto-sizes down to 22sp before ever wrapping.
- **Headline** (700, 28 to 32sp; 600 at 24sp): large screen headings and the largest badge initials.
- **Title** (600, 21sp / 27sp): top-bar titles. Title medium (600, 16sp / 22sp) for list-row titles; grid numerals use it at 17sp, bold when marked or today.
- **Body** (400, 16sp / 23sp): setting titles and dialog options. Body medium (400, 14sp / 20sp) for detail lines; body small (400, 12sp / 17sp) for footnotes.
- **Label** (600, 12sp / 16sp, +0.3sp): uppercase panel and section heads, weekday row, shell subtitles on secondary bars. Label large (600, 14sp) for the "in N days" count and guide-word month heads; label small (600, 11sp, +0.4sp) for chips.

### Named Rules
**The Weight Before Size Rule.** Rank first by weight and case, then by size. The scale has few sizes; a marked date is bold, not bigger.

**The Room for Malayalam Rule.** Never clip a Malayalam word or a day numeral; text survives 1.3x font scale. Grid cells grow with font scale (min height 58dp x scale up to 1.4) instead of shrinking type.

## Layout

Phone-first single column. The tab header sits under the status bar: a 52dp action row (calendar: Today, Search; then the Add button and overflow menu on every tab), a title row with the auto-sizing title (22 to 36sp) followed by prev/next on the calendar, then the turmeric subtitle, 14dp bottom padding. The month grid is seven equal columns inside 8dp side gutters; cell height is the larger of 1.08x cell width or 58dp scaled by font scale, so the grid breathes rather than squeezes. Panels sit 14dp from the screen edge; lists use 16dp side padding and 96 to 112dp of bottom padding. The year overview uses 3 month columns, 4 above 600dp width.

Spacing rhythm runs 4 / 8 / 10 / 14 / 18 / 20 / 24dp: 14dp between badge and text in rows, 18dp inside panels, 20dp horizontal inset for section heads and setting rows. Touch targets are at least 48dp; list rows are at least 64dp, setting rows 56dp.

## Elevation & Depth

Flat. Depth is tonal and drawn, not shadowed: the green shell frames the top and bottom, the lime ground sits between, and white panels separate themselves with a 1dp hairline edge (outline-variant) rather than a shadow. Coloured marks get their weight from the soot contour, not from elevation. Nothing on the main surfaces is elevated; only dialogs and bottom sheets keep Material's default elevation. The Add button is flat and gets its presence from pigment and contour.

### Named Rules
**The Drawn Edge Rule.** Separation comes from hairlines and contours, never from drop shadows or blur.

## Shapes

Soft rectangles and true circles. Circles belong to people and days: badges, day rings, today's disc, swatches. The one angular form is the turmeric star diamond, a rotated square with a soot stroke. Containers use gentle radii: 20dp panels, 14dp Add button, 12dp press areas on rows and grid cells, 10dp on tappable header titles, 6dp chips, 28dp on large sheets and the search field. The Malayalam-month line is a 2.5dp vertical turmeric rule with 2dp rounding.

## Components

### Shell Top Bar
Green slab, lime ink. Minimum 64dp under the status bar; title in title style, optional subtitle in label medium tinted turmeric. Back arrow and actions inherit lime. Every secondary screen uses it; the calendar uses the taller tab header with a display-size month.

### Navigation Bar
- **Style:** verdigris container, three destinations with rounded Material icons: Calendar (calendar month), Upcoming (celebration), People (groups).
- **Selected:** turmeric pill indicator, soot icon, lime label.
- **Unselected:** pale-leaf icon and label.
- **Motion:** switching tabs is a fast fade-through: outgoing fades in 60ms, incoming fades and scales from 0.97 over 210ms after a 60ms delay.

### Add Button
The single primary action, in the top action row of every tab header just before the overflow menu. Red-ochre fill, white 20dp plus icon and "Add" label, 40dp tall, 14dp corners, 1.5dp soot contour, 12dp/16dp start/end padding. Flat: no elevation. There is no floating action button.

### Panels
- **Corner Style:** 20dp.
- **Background:** panel white (dark-panel in dark); tip panels use turmeric wash.
- **Border:** 1dp hairline.
- **Internal Padding:** 18dp.
- **Title:** uppercase label in the shell colour, 8dp below. Rows inside are divided by 1dp hairlines.

### Event Badge (signature)
A person's mark: a circle filled with their pigment, a soot contour (2dp at 40dp+, 1.5dp below), and their initial in bold, ink chosen by luminance. A pirannaal adds a star diamond at 40% of the badge size, overlapping the top-right shoulder. Standard row size 42dp.

### Day Cell (signature)
A 38dp mark area over the numeral with the Malayalam day + naal beneath. Marked dates get a 3.2dp ring split into equal arcs per person's pigment (up to four), held between two 1.2dp ground-contour hairlines; the numeral stays fully visible inside. Today is a filled red-ochre disc with a white numeral. Star days add an 11dp diamond top-right. Past days fade (marks to 45%, numerals to 42%) and past marked numerals are struck through. Sundays read in ochre ink. The day a Malayalam month begins carries a turmeric rule down its left edge, the month name at its top, and its Malayalam label in bold turmeric.

### List Rows (Upcoming, People, Next)
Badge (42dp), 14dp gap, title (title medium, up to two lines, struck through once past) with exactly two single-line details in body medium stone: "star · Malayalam month day" (no Kollam year), then the English date, and a right-aligned "in N days" in label large, ochre ink within a week. 12dp rounded press area, min 64dp height. Close calls carry a turmeric-wash chip in uppercase label small.

### Year View Mini Month
Each month is a small grid of 10.5dp-based numerals. Today is a red-ochre disc at 0.94 of the cell radius. A marked day takes the first person's pigment as a ring centred at 0.90r with width 0.14r, and a ground-contour hairline at 0.99r with width 0.045r; the numeral drops to SemiBold at 0.86x so it stays inside the ring.

### Guide Headers
Sticky month heads in lists: uppercase English month in label large and the shell colour, followed by the Malayalam month span in turmeric ink.

### Colour Swatches
44dp circles from the person or shell pigment set, each with a soot contour; the selected one shrinks inside a second outer soot ring and shows a check.

### Settings Rows and Dialogs
Stock Material 3 rows (min 56dp, 20dp inset, shell-tinted 22dp icons), switches and radio dialogs, themed by the scheme. They are deliberately quiet.

### Motion
Screen navigation is a shared-axis X: content slides one tenth of the width over 280ms on an emphasized-decelerate curve (0.05, 0.7, 0.1, 1) with a short cross-fade. Month grid height animates over 240ms when week count changes. No predictive-back scale.

**The authored moment: the add button opens into the form.** A Material container transform (`ui/Motion.kt`), 420ms open and 320ms close on emphasized (0.2, 0, 0, 1). The button grows to fill the screen and stays opaque: its red ochre gives way to the ground, while its plus and soot contour fade in the first 90ms and its 18dp corners square off as it reaches full width. The form is laid out once at full size and scaled with the container (never re-laid out per frame), fading in from 90ms. Back or Save shrinks the form into the button, which regains its pigment last. Home holds still underneath, so nothing flashes through.

**Supporting motion explains a change, quickly.** The header month title slides a fifth of its width in the direction of travel (next month from the right), with the Malayalam span cross-fading under it. Month ⇄ year view is a fade-through with a 4% zoom: the year settles from slightly larger, the month grows into place. Chevrons turn 180° instead of swapping icons. Form and detail sections unfold from their top edge in 240ms. List rows slide and fade into place when a search filters them. The Today button fades and scales in when you leave the current month. Every animation follows the system "Remove animations" setting.

## Do's and Don'ts

### Do:
- **Do** give every coloured mark a contour: soot on pigment marks (2dp at 40dp and above, 1.5dp below), the ground contour on rings drawn on the ground.
- **Do** keep verdigris (or the user's chosen shell) on the header and bottom bar only, with lime ink.
- **Do** use red ochre for today, Sundays, near-term counts and the single primary action (the header Add button).
- **Do** use turmeric for star days and Malayalam-month marks; use turmeric ink (#9A6A00) for turmeric text on the light ground.
- **Do** circle dates with the person's pigment and keep the numeral fully visible.
- **Do** set every style in Anek Malayalam with tabular figures, ranking by weight and case before size.
- **Do** strike through and fade dates that have passed rather than removing them.
- **Do** separate panels with a 1dp hairline on white, 20dp corners, 18dp padding.

### Don't:
- **Don't** use pastel event chips or fill a whole day cell with colour; it covers the date.
- **Don't** add drop shadows or blur to panels or badges; depth is tonal and drawn.
- **Don't** introduce a second type family, for display or otherwise.
- **Don't** use red ochre or turmeric decoratively or for anything other than their jobs.
- **Don't** let meaning rely on colour alone: rings pair with initials and names, star days with the diamond shape, today with a filled disc.
- **Don't** shrink or clip Malayalam text to fit; let the cell grow.
