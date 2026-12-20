# monotonic_test

## 1. Identity & Role

`examples/monotonic_test.bas`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.MonotonicTest`. Elapsed-clock example, run directly without library loads.

## 2. Entry Contract

`main(args)` accepts and ignores the argument list (line 11); no input or globals. Falls through after thirteen lines. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or record templates. Stdout is the only stream used.

## 4. Precision, Date & Quirk Notes

`monotonic()` returns floating-point seconds from an unspecified origin (`src/eval.c:42296-42314`, `42329-42339`); measure differences, not UTC. `to_epoch(now())` samples UTC in whole seconds. String concatenation prints lowercase booleans (and integer lengths); none of the readings themselves is printed.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| MONO-R01 | `examples/monotonic_test.bas:12-18` | Entry | Print header, read monotonic value, test its kind and whether it is less than current epoch. | `-- type and origin`, `is_number=<bool>`, `origin_is_not_1970=<bool>`. |
| MONO-R02 | `examples/monotonic_test.bas:20-33` | After initial read | Print header; seed `prev` with a fresh sample; compare 2,000 further samples to immediate predecessors; a strict decrease permanently clears `ok`. Ties pass. | `-- never goes backwards`, `non_decreasing_over_2000_samples=<ok>`. |
| MONO-R03 | `examples/monotonic_test.bas:35-58` | Up to 1,000 tries | Each attempt samples `e0,m0,m1,e1` in that order. Only `m1-m0>0` AND `e1-e0=0` sets `found` and assigns `tries=1000`; increment still runs. Otherwise retry. | `-- resolves what the wall clock cannot`, `sub_second_interval_epoch_reports_as_zero=<found>`. |
| MONO-R04 | `examples/monotonic_test.bas:60-73` | Unconditional | Measure building 20,000 `x` characters; check elapsed `>0` and `<60`. | `-- measures real work`, `work_len=20000`, `elapsed_positive=<bool>`, `elapsed_plausible=<bool>`. |
| MONO-R05 | `examples/monotonic_test.bas:75-87` | Unconditional | Sample outer start then inner start; increment counter 5,000 times, sample inner end then outer end; compare `b1-b0<=a1-a0`. | `-- differences are what compose`, `inner_within_outer=<bool>`. |

## 6. External Calls & Error Propagation

Uses `monotonic`, `now`, `to_epoch`, `is_number`, `len` and print/string coercion. A failed native clock read is an unhandled `clock` error 1003 (`src/eval.c:42329-42339`). `GbPrint`/`GbNumber` cover values; a monotonic-seconds adapter separate from wall-clock/epoch is missing.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| MONO-V01 | MONO-R01–R05 | Real clocks in ordinary conditions. | Byte-exact `examples/monotonic_test.out`. |
| MONO-V02 | MONO-R02 | Script 2,001 readings with ties, then repeat with one decrease followed by recovery. | `non_decreasing_over_2000_samples=true`, then `false`. |
| MONO-V03 | MONO-R03 | `mdelta=0` with same epoch, then positive across a second, then positive in the same second. Also run with no qualifying attempt. | `...=true` on try 3; otherwise `...=false` after 1,000 attempts. |
| MONO-V04 | MONO-R01,R04–R05 | Script reading at least the epoch, work delta 0 or 60, inner delta larger than outer. | Origin false; delta 0 yields false/true, delta 60 true/false; nesting false. |

## 8. Open Questions, Dead Code & Risks

Origin inequality, a positive work interval and the 60-second bound are properties the example tests, not universal monotonic clock guarantees. Do not manufacture elapsed time or replace the work with a fixed length. No dead executable code.
