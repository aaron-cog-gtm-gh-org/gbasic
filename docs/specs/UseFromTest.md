# UseFromTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); `program demo(args)` in `examples/use_from_test.bas:1-8`; Java target `org.gbasic.migration.examples.UseFromTest`. Loads library `tools` from an explicit relative path (`:2`), calls `tools.double(21)` (`:4`), and assigns through exported modifier `loud` (`:6`). Callee library `examples/libs/tools.bas` (Java `org.gbasic.migration.examples.libs.Tools`, spec `docs/specs/Tools.md`).

## 2. Entry Contract

`args` bound, never read. No return value; exit 0. `tools.double(x)` returns `x * 2` (`examples/libs/tools.bas:2-4`). `loud` is an `export modifier … for assign` returning `upper(value)` (`examples/libs/tools.bas:6-8`); its result is stored in `msg`.

## 3. Files, Keys & Record Layouts

The library path `libs/tools.bas` resolves relative to the loading file's directory (`examples/`), independent of the working directory. No data files. Stdout pinned by `examples/use_from_test.out`: `42\nHELLO\n`. Stderr empty.

## 4. Precision, Date & Quirk Notes

`21 * 2` is an exact integer `42`. `upper` is locale-independent Unicode upper-casing; the input is ASCII. `print x` without parentheses (`:4,7`) is the same statement as `print(x)`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| UFT-R01 | `:2` | Program start | `use tools from "libs/tools.bas"`: register `tools.double` and unqualified modifier `loud` | none |
| UFT-R02 | `:1,8` | Entry/exit | ignore `args` | exit 0 |
| UFT-R03 | `:4`, `tools.bas:2-4` | — | `21 * 2` exact | `42` |
| UFT-R04 | `:6`, `tools.bas:6-8` | assignment with modifier | `msg = upper("hello")` | none |
| UFT-R05 | `:7` | — | print `msg` | `HELLO` |

## 6. External Calls & Error Propagation

No error branches are reachable: operands are literal and valid. A missing `libs/tools.bas` would be a load-time error before any statement; not reachable with the tracked tree.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| UFT-V01 | R01-R05 | none | `42\nHELLO\n` = golden |
| UFT-V02 | R02 | args `x`, `""` | same golden |
| UFT-V03 | R03, R04 | `Tools.doubleValue(21)`, `Tools.loud("hello")`, `Tools.loud("")` | `42` INTEGER, `HELLO`, `""` |

## 8. Open Questions, Dead Code & Risks

No dead code. Identical observable behavior to `examples/load_from_test.bas`: `use` is a compatibility alias for `load` (`docs/reference.md:988`). Both ports share `Tools`.
