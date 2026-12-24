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
| `logic/Reorder.kt` | Moving an exercise up or down, including between Usual and Sometimes |
| `logic/Format.kt` | Numbers, set summaries, "Yesterday" / "Tuesday" / "15 Dec" |
| `logic/WorkoutCsv.kt` | Reads Hevy exports and backups, writes backups |
| `logic/ImportPlan.kt` | Matches imported names to exercises, builds what to save |
| `ui/` | One file per screen, plus `MonthCalendar`, `TrendChart`, `Skier` (the countdown photo), `Components`, `ExerciseIcons`, `AppTheme`, `Patterns` (stripes, the card outline and the dashed ring) |

`logic/` is plain Kotlin with no Android code, so it is unit-tested directly.

## Looks

The phone is used in greyscale, so the theme is black, white and grey (the ski photos keep their
colour). Never use colour alone to show a state.

| Look | Means |
|---|---|
| Solid black (white in dark mode) | Done: gym day, visit made, tick button, a done exercise's icon. Also the picked chip |
| Bold stripes | Trip day |
| Solid grey circle | A visit still to do this week |
| Faint stripes | Ticked set row (on grey) |
| Dashed ring | Warm-up set |
| Solid ring | Today |

Lists are white cards with a soft shadow on a very pale grey page, never grey blocks: those run together.
Only the countdown card has an outline (`cardOutline`).

Gradients are for depth only and never show a state. They all run top to bottom, and live in `ExtraColors`
(`AppTheme.kt`). "Solid black" above is the `ink` gradient, dark grey to near black, except on the picked chip,
which is flat. Main buttons are `InkButton`.

## Database

Version 4 (v4 changed no tables, it only turned `perSide` on for Lateral raise with lunge. v3 added `exercise.extra`, `set_entry.calories` and `set_entry.floors`: a cardio exercise can log
one of the two as a third, optional number, never pre-filled. v2 added `exercise.perSide` and `set_entry.repsRight`, for exercises done per leg or arm: `reps` is
then the left side). When a table changes, raise the version and add an auto-migration in `AppDatabase.kt`,
or the app will crash on the phone's existing data. Room writes each version's layout to
`app/schemas/`; keep those files in git.

Every set has a unique `setKey`, so importing or restoring the same file twice adds nothing.

A backup holds sets and their exercises. It does not hold the trip date, weekly goal, hidden
flags, list order or step sizes.
