# Ski Ski Ski: architecture

Sideloaded, private gym log (Android, Kotlin + Compose, minSdk 33). Kilograms only.

## The main rule

There is no "workout" object. Each ticked set is one row, saved at once with today's date. Any day
with a set is a gym day. Nothing needs starting or ending.

## Status

- Built, unit-tested and smoke-tested on an emulator with made-up data.
- **Not yet checked on a real phone.**
- **Hevy import not yet checked against a real export.** Column names in
  `logic/WorkoutCsv.kt` are from memory.

## Commands

```
./gradlew testDebugUnitTest     # tests
./gradlew installDebug          # build and put it on the plugged-in phone
```

`installDebug` over an existing install keeps the data, as long as it is built on the same Mac
(same debug signing key). Uninstalling deletes the data.

## Map

All under `app/src/main/kotlin/com/eszter/skiskiski/`.

| File | What it does |
|---|---|
| `SkiApp.kt` | Holds the one `Repository` |
| `MainActivity.kt` | Tabs, the stack of screens opened on top, back, saving a backup |
| `data/AppDatabase.kt` | Room: `exercise`, `set_entry`, `settings`, one DAO |
| `data/Repository.kt` | Everything as in-memory `StateFlow`s, and the writes |
| `data/StarterExercises.kt` | The list added on first run |
| `logic/Prefill.kt` | Last visit's sets become today's rows. A changed weight carries to matching sets |
| `logic/Attendance.kt` | Gym days, week count, visits left before the trip, how well the skier does (last 7 days, not Monday to Sunday) |
| `logic/Trends.kt` | One chart point per visit, ranges, "+5 kg since October". Warm-ups left out |
| `logic/Reorder.kt` | Moving an exercise up or down within its list |
| `logic/Format.kt` | Numbers, set summaries, "Yesterday" / "Tuesday" / "15 Dec" |
| `logic/WorkoutCsv.kt` | Reads Hevy exports and backups, writes backups |
| `logic/ImportPlan.kt` | Matches imported names to exercises, builds what to save |
| `logic/SnowPile.kt` | Snow heaping up on a ledge, column by column, and being shaken off |
| `ui/` | One file per screen, plus `MonthCalendar`, `TrendChart`, `Skier` (the countdown photo), `Components`, `ExerciseIcons`, `AppTheme`, `Dots` (the shared dot drawing), `SegmentNumber` (the countdown number), `DotIcons` (icons for buttons and the menu), `Snow` (falling, lying and shaken off), `Patterns` (dot grids) |

`logic/` is plain Kotlin with no Android code, so it is unit-tested directly.

## Looks

The phone is used in greyscale, so the theme is black, white and grey (the ski photos keep their
colour). Never use colour alone to show a state.

| Look | Means |
|---|---|
| Solid black (white in dark mode) | Done: gym day, visit made, tick button, a done exercise's icon. Also the picked chip |
| Ring of dots with a flag | Trip day |
| Grey ring of dots | A visit still to do this week |
| Solid disc of dots | A visit made, or a gym day |
| Faint grid of dots | Ticked set row (on grey) |
| Dotted square | Warm-up set |
| Bold date | Today |

Lists are white cards with a soft shadow on a very pale grey page, never grey blocks: those run together.
Only the countdown card has an outline, in dots.

Gradients are for depth only and never show a state. They all run top to bottom, and live in `ExtraColors`
(`AppTheme.kt`). "Solid black" above is the `ink` gradient, dark grey to near black, except on the picked chip,
which is flat. Main buttons are `InkButton`.

### Dot matrix and snow

Dots are light, snow, or the outline of something to press or type in, or of the countdown card. Cards and other
blocks are otherwise smooth and solid, like the casing of a display. Don't put dots behind small text. The exceptions are the pale grid on a ticked set, and calendar dates on a
disc, which have a rim round the figures.

- There is one square grid for the whole screen. Dots sit `DotPitch` (2.5dp) apart, on whole screen pixels
  (`dotPitchPx()`), and fill `DOT` (90%) of their space. Both match Doto, whose dots are a tenth of its text size apart,
  so every heading is 25dp. Any other heading size would leave the grid.
- `Modifier.onMatrix()` nudges a thing onto the grid. Use `onMatrix(text = true)` on headings, and `dotSpan` for sizes.
  Titles, dot icons and the countdown therefore ignore the phone's text size setting. All other text follows it.
- Pictures are a `DotPattern` (`logic/DotPattern.kt`), written as rows of `#`, `o` and `.`, and drawn by `DotIcon` or
  `DotPicture`. `disc` and `ring` make the circles.
- Icons for buttons and the menu are dots, 11 by 11, in `DotIcons.kt`. They have two tones, both fading downwards like
  the dots under a chart's line: `#` is strong and `o` soft. Arrows and ticks are all `#`.
- Exercise icons are smooth, not dots: the vector files `res/drawable/ic_ex_*`. To add one, put the file there and its
  word in `ExerciseIcons.kt`. The dot versions in `DotIcons.kt` are not used by any screen.
- Draw many dots with `dots` or `dotGrid` (`Dots.kt`), which make one call to Android. Compose's `drawPoints` makes one
  per dot.
- The app's own icon is the Settings snowflake, copied as circles into `res/drawable/ic_launcher_foreground.xml`.
- The countdown is a near-black panel in both modes. Its number is not dots: `SegmentNumber` draws it smooth and
  slanted, like a seven-segment LED display, with the unlit segments and decimal points showing faintly.
- Buttons are pills and fields have square corners, both outlined in dots one dot thick. Use `InkButton` for main
  buttons, `PlainButton` for the rest, `Chips` for choices, and `TextBox`, `SearchField` or `NumberStepper` for fields.
  Solid ones (main buttons, a picked chip, a ticked set) leave a gap of one dot inside the outline, so it still shows.
- To outline something new, use `Modifier.wholeDots().dotOutline(...)` (`Dots.kt`). `wholeDots` makes it a whole number
  of dots in size, so that the dots meet at the corners. Material pads small buttons for touch, and the dots would go
  round the padding, so make them at least 48dp tall.
- Cards and other blocks have `AppCorner` corners, set as every theme shape.
- `DotFont` (Doto, `res/font/`, licence in `licenses/`) is for headings only, always round and at its heaviest.
  All other text is the phone's monospace font, set in `AppTheme.kt`, the number boxes included.
- Falling and lying snow are the same dots on the same grid, one plain dot each with no outline, so they are grey in
  light mode. `Snowfall` drops flakes on Home and Log. They settle on
  the countdown card or search box (`Modifier.snowLayer`), or fall down the sides, never over what is below. The two
  share a `SnowBank`, which saves its snow in a `SharedPreferences` file rather than Room.
- Shaking the phone knocks the snow off (accelerometer, on only while Home or Log is showing). `JOLT` and
  `FLAKES_PER_SECOND` in `Snow.kt` set how easily, and how fast it builds up.
- Snow stops when the app is out of sight. If the phone removes animations, nothing falls and the bank shows full.
- Photos and the lines of charts are left smooth. Moving a chart's points to the grid would misplace them.

## Database

Version 6 (v6 changed no tables, it merged Lunge (Dumbbell) into Lateral raise with lunge and hid Warm up. v5 replaced `exercise.usual` with `exercise.freeWeight`. The lists are Cardio (from the type), Machine and
Free weight. v4 changed no tables, it only turned `perSide` on for Lateral raise with lunge. v3 added `exercise.extra`, `set_entry.calories` and `set_entry.floors`: a cardio exercise can log
one of the two as a third, optional number, never pre-filled. v2 added `exercise.perSide` and `set_entry.repsRight`, for exercises done per leg or arm: `reps` is
then the left side). When a table changes, raise the version and add an auto-migration in `AppDatabase.kt`,
or the app will crash on the phone's existing data. Room writes each version's layout to
`app/schemas/`; keep those files in git.

Every set has a unique `setKey`, so importing or restoring the same file twice adds nothing.

A backup holds sets and their exercises. It does not hold the trip date, weekly goal, hidden
flags, list order or step sizes.
