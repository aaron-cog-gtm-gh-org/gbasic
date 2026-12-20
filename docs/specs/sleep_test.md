# sleep_test

## 1. Identity & Role

`examples/sleep_test.bas`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.SleepTest`. Effectful sleeping and return-kind example; no library loads.

## 2. Entry Contract

`demo(args)` ignores its argument list (line 1); no stdin/globals. Emits each result after the corresponding call returns. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or record templates. Stdout is the only stream used.

## 4. Precision, Date & Quirk Notes

Values `0.001` and `0.125` specify fractional seconds. The builtin returns the distinct `nothing` value, not `unknown`, the requested interval, or numeric zero.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| SLEEP-R01 | `examples/sleep_test.bas:9` | Entry | Call `sleep(0)` and test `is_nothing` on the result. | Prompt return; `true`. |
| SLEEP-R02 | `examples/sleep_test.bas:13` | After first call | Call `sleep(0.001)`; test result as above. | Roughly 1 ms request; `true`. |
| SLEEP-R03 | `examples/sleep_test.bas:14` | After second call | Call `sleep(0.125)`; test result as above. | 125 ms request; `true`. |

## 6. External Calls & Error Propagation

Callable primitives: `sleep`, `is_nothing`, `print`; no traps. See `src/eval.c:41697-41729` for input checks and conversion to seconds/nanoseconds; negative sleep errors. POSIX resumes after incidental signal interruption, but a runtime session interrupt stops sleep and raises `interrupted` (1003; `src/eval.c:41795-41809`). The sample exercises neither kind of interruption. `GbPrint.Missing.NOTHING` exists; a blocking sleeper preserving fractional waits is not in the runtime.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| SLEEP-V01 | SLEEP-R01–R03 | Run normally; instrument the three requested intervals separately for unit testing. | Byte-exact `examples/sleep_test.out`; the requests must occur in source order. |
| SLEEP-V02 | SLEEP-R01–R03 | Bound real zero sleep and time a real `0.30` sleep (as in `tests/run_core.sh:35-64`). | Zero returns nothing promptly; elapsed 300 ms or more for `0.30`. |
| SLEEP-V03 | SLEEP-R01 | Direct primitive call with `-1`. | Invalid-function-call diagnostic, not `nothing`. |

## 8. Open Questions, Dead Code & Risks

The stdout golden alone cannot detect a no-op sleep. Prior return behavior in comments is historical; no dead executable code.
