# KeywordStabilityTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); `program demo(args)` in `examples/keyword_stability_test.bas:1-39` plus function `counts_to_two` (`:41-47`); Java target `org.gbasic.migration.examples.KeywordStabilityTest`. Proves `end`, `next` and `loop` stay usable as variable names and labels, while `dates` modifiers `end of month` / `next monday` still parse. Callees: `stdlib/dates.bas` (Java `org.gbasic.migration.stdlib.Dates`), `{date}` modifier (`GbDateTime.parseCivil`).

## 2. Entry Contract

`args` bound, never read. Exit 0. Stdout pinned by `examples/keyword_stability_test.out`: `15`, `2026-05-31`, `2026-05-18`, `ok`, `works`, `3`, `2`. Stderr empty.

## 3. Files, Keys & Record Layouts

No files. Variables: `today` (date 2026-05-15, a Friday), `end`, `next`, `x`, `y`, `loop`; function-local `i`.

## 4. Precision, Date & Quirk Notes

`end + next` = exact `15`. `end of month` of 2026-05-15 = 2026-05-31. `next monday` from Friday 2026-05-15 = 2026-05-18 (strictly after). Dates print ISO `YYYY-MM-DD`. Label `end:` (`:15`) is reached by falling through; nothing jumps to it. `goto loop` (`:45`) jumps backward to label `loop:` (`:43`), forming a post-test loop.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| KST-R01 | `:2,4` | start | load dates; `today{date}= "2026-05-15"` | none |
| KST-R02 | `:6-8` | — | `end=5`, `next=10`, sum | `15` |
| KST-R03 | `:10-13` | — | `x = end_of_month(today)`, `y = next_monday(today)` | `2026-05-31`, `2026-05-18` |
| KST-R04 | `:15-16` | fall through label | — | `ok` |
| KST-R05 | `:18-21` | `end = 1` true | — | `works` (false branch DEAD: `end` was just set to 1) |
| KST-R06 | `:36-37` | — | `loop = 3` | `3` |
| KST-R07 | `:38,41-47` | `i < 2` after increment | i: 0→1 (jump) →2 (fall through), return 2 | `2` |

## 6. External Calls & Error Propagation

No error branches reachable. Integer adds cannot overflow (warning 2112 needs values past 2^53).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| KST-V01 | R01-R07 | none | golden |
| KST-V02 | R01-R07 | `run(out, err)` | golden stdout; empty stderr |
| KST-V03 | R07 | `counts_to_two()` | exact INTEGER `2` |

## 8. Open Questions, Dead Code & Risks

The implicit else of `:19` is DEAD. The program's point is parser behavior (keywords as identifiers); Java has no such ambiguity, so the port preserves only observable output. The comment block `:23-35` is documentation only.
