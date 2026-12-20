# examples/datetime_layout_test.bas

| | |
|---|---|
| Source | `examples/datetime_layout_test.bas` (`program main( args )` + `function check`) |
| Golden | `examples/datetime_layout_test.out` (6 section headers, 43 `ok   ...` lines, no stderr) |
| Java | `org.gbasic.migration.examples.DatetimeLayoutTest` |
| Runtime | `GbDateLayout.string/render`, `GbCalendar.parseDate/parseDateTime/parseTime`, `GbTimeError.trap` |

## Purpose
`{string "LAYOUT"}value` renders a datetime through a layout: date parts UPPERCASE, time parts lowercase; 1–2 letters a number, 3 a short name, 4 a long name; `am/pm` switches to a 12-hour clock.

## `check` — `ok   ` / `MISMATCH label: got X, want Y` (comma), returns `nothing`.

## Modifier checks (eval.c `{string}` with arguments)
1. Subject not a datetime → "a layout applies to a date or time, and this is TYPE; `{string}` with no argument renders any value" (TYPE from `builtin_type_name`: `number`, `string`, …).
2. More than one argument → "`{string}` takes ONE layout -- a list of layouts is for reading, as in `{date \"A\", \"B\"}`".
3. Layout not text → "`{string}`'s layout must be text".
4. Render; a render failure raises its message (error 1003, domain `modifier`).
`{string}` with no argument is the ordinary rendering (Java `GbPrint.format`).

## Render algorithm (`datetime_render_layout`)
* `ampm` = layout contains `[aApP][mM]` anywhere.
* Non-ASCII-letter chars are copied verbatim.
* `Y` run (max 4): time-only → "`Y` needs a date and this is a time-only value"; 4 → `%04d` year; 2 → `%02d` year%100; else unknown token.
* `M` run (max 4): needs a date; 1 `%d`, 2 `%02d`, 3 `Jan`…, 4 `January`….
* `D` run (max 4): needs a date; 1 `%d`, 2 `%02d`, 3 `Sun`…, 4 `Sunday`… (Sakamoto, Sunday = 0).
* `h` run (max 2): hour, or `h%12` with 0→12 when `ampm`; `m`, `s` runs (max 2): `%d`/`%02d`.
* `a/A/p/P` followed by `m/M`: `pm`/`am` by the **hour** (≥ 12 → pm); upper case iff the second letter is `M`. Otherwise unknown token.
* Any other letter → unknown token: the whole ASCII-letter run (≤ 24 chars) is named: "`RUN` is not a date layout token -- the tokens are YYYY YY, M MM MMM MMMM, D DD DDD DDDD, h hh, m mm, s ss and am/pm, and anything else goes outside the layout".
* Longer runs split greedily: `YYYYY` = `YYYY` + `Y` (→ unknown).

## Vectors (`d = {datetime} "2026-03-07 14:05:09"`, a Saturday)
* Common: `YYYY-MM-DD` → `2026-03-07`; `YYYY-MM-DD hh:mm:ss` → `2026-03-07 14:05:09` (= `{string}d`); `DD/MM/YYYY` → `07/03/2026`; `M/D/YY` → `3/7/26`; `YYYYMMDD` → `20260307`.
* Widths: `M` 3, `MM` 03, `MMM` Mar, `MMMM` March, `D` 7, `DD` 07, `DDD` Sat, `DDDD` Saturday, `YY` 26, `DDDD, D MMMM YYYY` → `Saturday, 7 March 2026`.
* Weekdays (oracle: coreutils `date`): 2026-01-01 Thursday, 2026-02-01 Sunday (the `m < 3` branch), 2024-02-29 Thursday, 2000-02-29 Tuesday, 1900-03-01 Thursday, 1970-01-01 Thursday, 2026-12-31 Thursday.
* 12-hour: `hh:mm` 14:05; `h:mm pm` 2:05 pm; `h:mm PM` 2:05 PM; 00:00 → 12:00 am; 12:00 → 12:00 pm; 11:59 → 11:59 am; 23:59 → 11:59 pm.
* Precision: a DAY value renders `hh:mm:ss` as `00:00:00`; `{time} "14:05:09"` renders `hh:mm:ss`; `YYYY` on it → message contains `needs a date`.
* Refusals (`on error goto next`, `error.clear()` after each): `ZZZ` (message names `ZZZ` and says `not a date layout token`), `Business hh:mm` names `Business`, `YYY` names `YYY`, `{string "YYYY"}42` → `applies to a date`, `{string "YYYY", "MM"}d` → `takes ONE layout`.
* Controls: `plain {string}= d` → `2026-03-07 14:05:09`; `{string}42` → `42`; `"Posted " + {string "D MMM YYYY"}d` → `Posted 7 Mar 2026`; `{trimmed; datetime; string "D MMM YYYY"}"  2026-03-07 14:05:09  "` → `7 Mar 2026`.

## Java mapping notes
* The modifier chain is applied right-to-left as written: `trimmed` (C `isspace`: space, \t, \n, \v, \f, \r), `parseDateTime`, `string`.
* `bad = {string "YYYY"}t` etc. never assign (the statement raised); Java only needs the trapped message.
