# Tools

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); library `tools` in `examples/libs/tools.bas:1-9`; Java target `org.gbasic.migration.examples.libs.Tools`. `examples/load_from_test.bas:2-7` and `examples/use_from_test.bas:2-7` import this physical file and exercise both exports. The only builtin callee is `upper` (`examples/libs/tools.bas:7`); `double` uses the language's multiplication operator.

## 2. Entry Contract

- `tools.double(x)`: one required, untyped, read-only parameter; returns `x * 2` (`examples/libs/tools.bas:2-4`). Result is a number, money, or duration when the evaluator supports that operand; it does not parse numeric text.
- `loud`: exported assignment modifier with implicit read-only right-hand `value`; returns uppercase text for the caller's destination (`examples/libs/tools.bas:6-8`).
- No main, independent exit code, receiver, globals, or mutations of input values.

## 3. Files, Keys & Record Layouts

None. The library neither performs file operations nor prints. The caller programs' output is not a side effect of either export (`examples/libs/tools.bas:1-9`).

## 4. Precision, Date & Quirk Notes

The literal `2` is an exact integer. Use checked exact integer/decimal arithmetic through `GbNumber` where representable, preserve inexact input as inexact, and preserve the language's fallback and warning 2112 when exactness is lost (`examples/libs/tools.bas:3`; `src/eval.c:49655-49732`). The operator also scales money in its own currency at checked fixed-point precision and durations by calendar months and whole seconds, not by an assumed month length (`src/eval.c:49402-49446,49535-49560`). No dates are computed. `loud` uses the same full Unicode 16.0 uppercase and invalid-byte behavior as `Text`, not an independent casing rule (`src/eval.c:2698-2706,18646-18658`; `src/unicode_case.h:1-5`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| TO-R01 | `examples/libs/tools.bas:1-9` | Library imported | Register qualified function `double` and exported assignment modifier `loud` | No stdout; both callable in the importing scope |
| TO-R02 | `examples/libs/tools.bas:2-4` | One numeric argument; exact product representable or input already inexact | Multiply by exact integer `2` | Product; exact/inexact kind follows operator |
| TO-R03 | `examples/libs/tools.bas:3` | Exact numeric product cannot fit the exact representation | Fall back to binary product; all exact integer overflows warn 2112; decimal fallback warns if the binary result is not below `2^53` in magnitude (`src/eval.c:3172-3174`) | Inexact product plus applicable warning; caller policy can escalate it |
| TO-R04 | `examples/libs/tools.bas:3` | Input is money | Scale stored amount by 2 without changing currency; reject overflow | Doubled money, or error 1003 `money value is out of range` |
| TO-R05 | `examples/libs/tools.bas:3` | Input is duration | Double its month total and its fixed-second total, then rebuild duration | Duration, not a number |
| TO-R06 | `examples/libs/tools.bas:2-3` | Wrong arity reaches runtime, or operand has no supported multiplication | Refuse at call boundary or at operator, respectively | Error 1003; no successful product |
| TO-R07 | `examples/libs/tools.bas:6-8` | `loud` receives a string | Compute `upper(value)` | Uppercased text for assignment |
| TO-R08 | `examples/libs/tools.bas:7` | `loud` receives a nonstring | Propagate builtin refusal | Error 1003, `upper expects a string` |

## 6. External Calls & Error Propagation

The multiplication overloads and diagnostics are in `src/eval.c:49402-49446,49535-49560,49609-49732`. Numeric-looking strings are rejected by `src/eval.c:7199-7213`; `unknown` has its own arithmetic refusal. Runtime arity is checked at `src/eval.c:18355-18394`. `upper` rejects nonstrings without coercion (`src/eval.c:18646-18658`). There is no local load, fallback, or error trap.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| TO-V01 | TO-R01, TO-R02, TO-R07 | Import; call `double(21)`; assign `"hello"` through `loud` | Exact integer `42`; destination `"HELLO"`; matches the two caller fixtures |
| TO-V02 | TO-R02 | `double(0)`, `double(-1.25)`, `double(1e0)` | Exact integer `0`, exact decimal `-2.5`, inexact number `2` |
| TO-V03 | TO-R03 | `double(9223372036854775807)` with default warning policy | Inexact binary result `2^64`; warning 2112 |
| TO-V04 | TO-R04 | `double` of USD `1.25`, then USD `5000000000000.00` | USD `2.50`; second call errors 1003 due to signed scaled-unit overflow |
| TO-V05 | TO-R05 | Double a duration of 2 months, and of 3 seconds | Duration of 4 months, and duration of 6 seconds |
| TO-V06 | TO-R06 | `double("21")`; `double(unknown)`; call function value with no args | Error 1003 in each case; no coercion or result |
| TO-V07 | TO-R07, TO-R08 | Apply `loud` to `""`, `"straße"`, then `42` | `""`, `"STRASSE"`, then error 1003 `upper expects a string` |

## 8. Open Questions, Dead Code & Risks

`examples/libs/tools.bas:5` is blank; no dead executable code, and no direct golden. The caller goldens `examples/load_from_test.out:1-2` and `examples/use_from_test.out:1-2` cover just the integer and ASCII cases. A Java numeric-only API would omit source-supported money and duration inputs; casing has the same Unicode/byte-parity risk as `Text`.
