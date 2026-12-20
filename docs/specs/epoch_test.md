# epoch_test

## 1. Identity & Role

`examples/epoch_test.bas`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.EpochTest`. Unix-second conversion and round-trip example, run directly; no loaded modules.

## 2. Entry Contract

`demo(args)` receives the argument list, never reads or mutates it (line 6). No stdin or globals; normal fallthrough after six lines. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or record templates. Stdout is the only stream used.

## 4. Precision, Date & Quirk Notes

`now()` and `from_epoch` produce UTC civil second-precision values (`src/eval.c:42140-42148`, `42364-42385`); the example header's local-rendering explanation predates that behavior. `to_epoch` returns exact integer seconds; `number(datetime)` returns the epoch via the floating-point number path (`src/eval.c:42257-42265`, `43338-43347`). Separate `now()` reads can differ; the comparison is inclusive and permits backwards clock movement.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| EPOCH-R01 | `examples/epoch_test.bas:8-9` | Entry | `e=to_epoch(now())`; compare to `floor(e)`. | `epoch_int <bool>`. |
| EPOCH-R02 | `examples/epoch_test.bas:12-13` | Next clock read | `d=number(now())-e`; check `-2<=d<=2`. | `now_matches <bool>`. |
| EPOCH-R03 | `examples/epoch_test.bas:16-17` | Unconditional | Double conversion on `1751313600`, then `e`; compare each to input. | `rt_fixed <bool>`, then `rt_now <bool>`. |
| EPOCH-R04 | `examples/epoch_test.bas:20-23` | Unconditional | `start=1000000000`; add `3600` to round-tripped start and subtract start; separately subtract round-tripped starts `1000086400-1000000000`. | `plus_hour 3600`, then `day_seconds 86400`. |

## 6. External Calls & Error Propagation

Builtins `now`, `to_epoch`, `from_epoch`, `number`, `floor`, `string`, `print`; no error traps. `from_epoch` refuses non-integer/non-finite seconds (`src/eval.c:42349-42375`). Existing `GbDateTime.utc`, `GbNumber` and `GbPrint` cover representation/formatting; add or share a UTC clock/epoch adapter, not a local-zone interpretation.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| EPOCH-V01 | EPOCH-R01–R04 | Stable wall clock; run also with a non-UTC default zone. | Byte-exact `examples/epoch_test.out`. |
| EPOCH-V02 | EPOCH-R02 | Two injected whole-second reads with differences `-3,-2,0,2,3`. | `now_matches false,true,true,true,false` respectively; other lines unchanged. |
| EPOCH-V03 | EPOCH-R03–R04 | Primitive conversion inputs `0,-1,0.5`. | Round-trip `0,-1`; reject `0.5`. |

## 8. Open Questions, Dead Code & Risks

No commented-out branch. A host clock step or delay over two seconds may legitimately print `now_matches false`.
