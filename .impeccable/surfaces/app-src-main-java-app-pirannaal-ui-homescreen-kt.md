---
version: 1
slug: "app-src-main-java-app-pirannaal-ui-homescreen-kt"
primary_target: "app/src/main/java/app/pirannaal/ui/HomeScreen.kt"
related_targets: ["app/src/main/java/app/pirannaal/ui"]
---

# Surface: Pirannaal app (calendar home and all screens)

Mode: Operate. Native Android (Compose, Material 3). Code-led build from the chosen sketch `.impeccable/mocks/decision/assigned.html`.
Audience: Malayali families incl. elders; primary jobs: react to reminders, plan ahead. Calendar is home.
Constraints: never clip or cover a day number; Malayalam script needs room; survives font scale 1.3; 48dp targets; light and dark schemes both first-class.

## Direction contract

THESIS: A working calendar painted in the five Kerala mural pigments: the pigments do jobs (shell, today, star days, ink), held inside a soot contour. It refuses the category default of a grey Material calendar with pastel event chips and a balloon icon.

OWN-WORLD: Verdigris green #1E4D33 owns the shell (header, bottom bar); lime-white #F2F0EA ground; red ochre #B4381F for today, Sundays and the primary action; turmeric #DFA32A for pirannaal/star marks and Malayalam-month lines; soot #161311 for ink and the 1.5–2dp contour that holds every coloured mark. Dark: soot ground, green shell deepened, pigments unchanged. One family, Anek Malayalam, for both scripts; tabular figures; rank by weight and case before size.

STORY: The visitor opens to this month, sees today, sees whose dates are coming (circled in their colour, star days with a turmeric diamond), reads the Malayalam date and naal of any day, taps a day or a person to see why the pirannaal falls there, and adds someone with the FAB.

FIRST VIEWPORT: Green header: English month (display) with the Malayalam month span and Kollam year below in turmeric, prev/next and search. Weekday row. Month grid of cells: big English numeral, Malayalam day number + naal beneath; marked dates ringed in the person's pigment with a soot contour; today a filled red-ochre disc; past marked dates struck through; the day a Malayalam month begins carries a turmeric label. Below: "Next" panel with the next 3 dates from today (other months list that month), badge + title + detail + "in N days". A red-ochre "+ Add" button (soot contour) in every tab header's action row, beside Search and the overflow menu, so nothing in the lists is ever covered (replaced the bottom-right FAB after review). Green NavigationBar: Calendar / Upcoming / People (party-popper icon for Upcoming).

FORM: Mural pigments, position 6 on my ordered grounded list (assigned by the roll); seed:1a1c72524eec3959. Raises: circled-not-covered dates (doujin), tabular figures (ikeda), weight/case ranking (timetable), passed dates stay struck through (ticket wallet), guide-word sticky heads naming English + Malayalam months (lexicon), one type family (emigre). Signature move: the soot-contoured pigment ring/diamond marking people's days, and the Malayalam-month line running through the English grid. Motion: shared-axis horizontal month swipe; fast fade-through between tabs; no predictive-back scale.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
