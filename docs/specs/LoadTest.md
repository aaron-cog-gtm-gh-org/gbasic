# LoadTest

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); explicit program `demo` in `examples/load_test.bas:13-21`; Java target `org.gbasic.migration.examples.LoadTest`. Entered by running the source file. It loads its own `math` and `text` declarations (`examples/load_test.bas:1-15`), calls qualified `math.add`, applies `shout`, and prints twice. `shout` calls builtin `upper`. There are no upstream source files; the same-named `examples/libs/text.bas` is not this program's library.

## 2. Entry Contract

- `program demo(args)` / Java `main(String[] args)`: gBASIC binds `args` to the zero-based array of strings after the script path (`docs/reference.md:950-952`). No read, write, or mutation of `args` occurs (`examples/load_test.bas:13-21`). No explicit return or exit; success reaches the block end.
- `math.add(a,b)`: two required, untyped, read-only values, returning `a + b` (`examples/load_test.bas:1-5`); the only call supplies exact integers. The declaration itself does not impose a numeric-only type.
- `text.shout`: exported assignment modifier; takes the implicit, read-only RHS `value`, returns uppercase text, and does not perform the destination write itself (`examples/load_test.bas:7-11,19`).
- `msg` is program state created by the assignment; there are no external mutable globals or parameters.

## 3. Files, Keys & Record Layouts

No data files, keys, record schemas, file reads/writes, or stdin. Stdout only; `examples/load_test.out:1-2` pins bytes `5\nHELLO\n` (UTF-8/LF). The two same-file imports do not introduce a Java runtime source-file dependency.

## 4. Precision, Date & Quirk Notes

`2`, `3`, and their sum are exact integers in the executed path (`examples/load_test.bas:3,17`); use the `GbNumber` integer/add and gBASIC display conventions, not decimal reformatting. Generic `+` honors the evaluator's operand types; with a string operand it concatenates canonical text (`src/eval.c:49445-49462`). `upper` uses full locale-independent Unicode casing and rejects nonstrings (`src/eval.c:2698-2706,18646-18658`); this program passes only ASCII `"hello"`. No rounding beyond ordinary operator behavior, date, or time-zone logic.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| LT-R01 | `examples/load_test.bas:1-5,14` | Program import registration | Resolve and register same-file library `math` and its `add` declaration; do not run its body | Qualified `math.add` available; no stdout |
| LT-R02 | `examples/load_test.bas:7-11,15` | Program import registration | Resolve and register same-file library `text` and its exported assignment modifier | Unqualified `shout` available for assignment; no stdout |
| LT-R03 | `examples/load_test.bas:13,21` | Enter `demo` and reach the block end | Bind but ignore the argument array; finish normally | No entry/end text; successful completion |
| LT-R04 | `examples/load_test.bas:2-4,17` | First print evaluates its argument | Call `math.add(2,3)`; calculate exact `5`; print canonical display | First line `5\n` |
| LT-R05 | `examples/load_test.bas:8-10,19` | Assignment reaches `msg{shout}= "hello"` | Bind `value = "hello"`; return `upper(value)`; store returned text as `msg` | `msg = "HELLO"`; no stdout from assignment |
| LT-R06 | `examples/load_test.bas:20` | Assignment succeeded and execution continues | Print `msg` without quotes | Second line `HELLO\n` |
| LT-R07 | `examples/load_test.bas:9` | Modifier tested in isolation with a nonstring, not reachable from line 19 as written | `upper` refuses the value | Error 1003, `upper expects a string` |

## 6. External Calls & Error Propagation

Program loads register before executable statements (`docs/reference.md:2440-2457`); unqualified-path loads find same-file declarations before the external search (`src/eval.c:12957-12986`). `math.add`, `upper` and both prints have fixed valid operands/arity on the shipped path. There are no traps, retries, fallback imports, or CLI-driven error branches in this fixture. LT-R07 describes builtin behavior, not a failing invocation of the intact entry point.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| LT-V01 | LT-R01–LT-R06 | Run with no command-line arguments | Stdout exactly `5\nHELLO\n`; normal completion; matches `examples/load_test.out` |
| LT-V02 | LT-R01–LT-R06 | Run with arguments `"unused"`, `""` | Same bytes and completion; arguments do not select another path |
| LT-V03 | LT-R05, LT-R07 | Isolated modifier calls with `""` and integer `42` | Empty string success; error 1003 for integer. The second is not a CLI branch |

## 8. Open Questions, Dead Code & Risks

No dead executable code, unresolved loads, or hooks. `examples/load_test.bas:6,12,16,18` are blank. A port may share the uppercase operation with `Text`, but must not treat the same-file declaration as an import of the standalone library. The fixed golden does not exercise invalid modifier operands or every meaning of `+`.
