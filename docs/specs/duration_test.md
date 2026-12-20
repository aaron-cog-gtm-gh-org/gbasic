# duration_test

## 1. Identity & Role

`examples/duration_test.gb`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.DurationTest`. Fixed civil datetime addition; standalone top-level example, no loads or in-repo library caller.

## 2. Entry Contract

No named entry or parameters; no input/state; falls through after three stdout lines. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or record templates. Stdout is the only stream used.

## 4. Precision, Date & Quirk Notes

The `{date}` assignment parses a datetime, not a string at subsequent uses. It preserves the supplied seconds precision; durations are typed values, not numeric date offsets.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| DUR-R01 | `examples/duration_test.gb:1-4` | Entry | Parse `2026-05-15 13:10:00`; construct `d1=1 hour 20 minutes` and `d2=2 days`. | No output yet. |
| DUR-R02 | `examples/duration_test.gb:6-8` | Unconditional | Print `start`, `start+d1`, `start+d2` independently. | `2026-05-15 13:10:00`, `2026-05-15 14:30:00`, `2026-05-17 13:10:00` on successive lines. |

## 6. External Calls & Error Propagation

Only the core `{date}` assignment, duration construction/addition and `print`; no traps. `GbDateTime`, `GbDuration` and `GbPrint` already cover the arithmetic/rendering here; constructing the fixed typed date needs no common parser unless one is shared with other ports.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| DUR-V01 | DUR-R01–R02 | Run with no args, then optionally ignored CLI args. | Byte-exact `examples/duration_test.out`; no trailing text. |

## 8. Open Questions, Dead Code & Risks

No branches or dead executable code. Adding the second duration to the first result would incorrectly keep `14:30:00`.
