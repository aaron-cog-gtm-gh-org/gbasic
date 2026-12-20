# now_test

## 1. Identity & Role

`examples/now_test.bas`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.NowTest`. Wall-time datetime kind, arithmetic and date-lens example; no external gBASIC callers or loads.

## 2. Entry Contract

Top-level script; no declared input parameters or globals outside this invocation. Four stdout lines, then fallthrough. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or record templates. Stdout is the only stream used.

## 4. Precision, Date & Quirk Notes

The opening comment says local time, but current zero-argument `now()` is UTC at second precision (`src/eval.c:42140-42148`, `42201-42210`). Datetimes are zone-less civil values. `{day}=` in line 21 is a precision comparison, not assignment to `n`. No `today()` call exists.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| NOW-R01 | `examples/now_test.bas:7-8` | Entry | Fetch `n=now()` once and call `type(n)`. | `datetime`. |
| NOW-R02 | `examples/now_test.bas:12-14` | Unconditional | `later=n+1 hour`; test `later>n`. | `true` for an ordinary valid `n`. |
| NOW-R03 | `examples/now_test.bas:16-18` | Unconditional | `tomorrow=n+1 day`; test `tomorrow>n`. | `true` for an ordinary valid `n`. |
| NOW-R04 | `examples/now_test.bas:21-22` | Unconditional | Compare `n` with itself with the day lens. | `true`. |

## 6. External Calls & Error Propagation

Uses `now`, `type`, duration addition, datetime ordering, day-precision comparison, `print`; no traps. Native clock failure propagates (`src/eval.c:42183-42200`). Existing types cover arithmetic/rendering; use shared UTC clock and precision comparison/truncation rather than record equality as the general lens.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| NOW-V01 | NOW-R01–R04 | Clock UTC `2026-12-31 23:59:59` (and live clock). | Byte-exact `examples/now_test.out`; calculated local fields cross the year boundary. |
| NOW-V02 | NOW-R04 | Primitive day lens compares different times on the same day and then adjacent days. | Equal for same day; unequal otherwise. |

## 8. Open Questions, Dead Code & Risks

No executable alternate branch; comments about expiry and `today` are illustrative only. Never print the sampled instant.
