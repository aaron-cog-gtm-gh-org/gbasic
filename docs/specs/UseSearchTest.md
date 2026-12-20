# UseSearchTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); `program demo(args)` in `examples/use_search_test.bas:1-5`; Java target `org.gbasic.migration.examples.UseSearchTest`. `use math` without a path (`:2`) makes the interpreter search for a file declaring `library math`; it prints `math.add(10, 5)` (`:4`). Callee: `examples/library_test.bas` `library math` (Java `org.gbasic.migration.examples.LibraryTest.add`).

## 2. Entry Contract

`args` bound, never read. Exit 0. Stdout `15\n` (`examples/use_search_test.out`). Stderr: one warning 2103 line (below).

## 3. Files, Keys & Record Layouts

Search (src/eval.c library resolution, `warn_fmt(2103, …)` at `src/eval.c:13157-13163`): candidates in the program's directory that declare `library math` are `examples/library_test.bas` and `examples/use_test.bas`. The first match wins; each other match is reported. Native stderr, run as `GBASIC_PATH=stdlib ./gbasic examples/use_search_test.bas` from the repository root:

```
warning: library 'math' resolved to examples/library_test.bas; ALSO FOUND and not used: examples/use_test.bas at examples/use_search_test.bas:2:5 [2103]
```

## 4. Precision, Date & Quirk Notes

`10 + 5` exact integer `15`. The warning's paths are spelled relative to how the program path was given; Java pins the repo-root spelling.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| UST-R01 | `:2`, `src/eval.c:13157-13163` | two files declare `library math` beside the program | resolve to the first; warn for the other | stderr 2103 line |
| UST-R02 | `:4`, `examples/library_test.bas` | — | `math.add(10, 5)` | `15` |
| UST-R03 | `:1,5` | entry/exit | ignore args | exit 0 |

## 6. External Calls & Error Propagation

No error branches. If no candidate existed the load would fail before execution; not reachable with the tracked tree.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| UST-V01 | R02 | none | stdout golden |
| UST-V02 | R01-R03 | `run(out, err)` | stdout `15\n`; stderr exactly the 2103 line + LF |

## 8. Open Questions, Dead Code & Risks

The warning depends on the repository layout at run time (which files declare `library math`); the Java port hard-codes the layout observed in the tracked tree. Adding or removing a `library math` file under `examples/` changes native stderr but not the Java port.
