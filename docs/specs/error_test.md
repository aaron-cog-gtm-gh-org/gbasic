# error_test — deep spec

## 1. Identity & Role
- Source: `examples/error_test.gb` (68 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — error handling: `on error goto next`, `if error`, `error.*` fields, `goto label` handler, propagation out of a function, errors inside `with lock`, `on error stop`.
- Callers: none. Callees: `print`, `read`, `lock` (via `with lock`), `error.clear`. Java target: `org.gbasic.migration.examples.ErrorTest`. Oracle: `examples/error_test.out` (12 lines).

## 2. Entry Contract
- Top-level script, no arguments/stdin/env.
- Relative paths resolve against the PROCESS WORKING DIRECTORY. The golden is produced with the working directory at the repository root (where `examples/` exists). Exit 0; stderr empty in that case.
- Java: `ErrorTest(Path baseDir, PrintStream out, PrintStream err).run()`; `main` uses the working directory, `System.out`, `System.err`.

## 3. Files, Keys & Record Layouts
| Path (relative) | Lines | Operation | Behaviour |
|---|---|---|---|
| `examples/no_such_error_file.txt` | :25-26 | `read(f)` whole file | Absent in the tree → refused, code 1004, source `file operation`, message `could not read file: examples/no_such_error_file.txt (No such file or directory)`. If present, its contents are printed. |
| `examples/tmp_error_lock_test.txt` | :58-61 | `with lock(f)` | `open(O_RDWR|O_CREAT, 0666)` + exclusive `flock` for the body, released after it (also on error). The file is CREATED and left behind (gitignored `examples/tmp_*.txt`). If it cannot be opened (e.g. no `examples/` directory) the runtime writes `<path>: <strerror>` to stderr (perror) and skips the body WITHOUT raising (`src/eval.c` `lock_path_ex` / `eval_stmt_case_with_lock`). |

## 4. Precision, Date & Quirk Notes
- Error state (one per program): fields message, line, column, code, source; readers return `""`/0 when there is no error.
- `on error goto next`: a failing statement is abandoned and the next statement runs; the error is UNACKNOWLEDGED until `if error then` tests it (testing acknowledges it). A second error while one is unacknowledged stops the program (observed; not reachable here because every error is tested and cleared).
- `on error goto label`: the jump acknowledges the error; `if error` is then false while `error.message` is readable (:36-43).
- An error inside a function propagates to the caller's statement under the caller's handler (:46-56); `return 99` never runs.
- `on error stop` (:67): an error would end the program; none follows.
- Located values (observed with the interpreter built from this tree): undefined variable at 3:1 code 1001 source `undefined variable`; `1 / 0` at top level 13:7 code 1002 source `division`; inside `failer` 47:11; `missing_function()` 19:1 code 1003 source `invalid function call`, message `undefined function: missing_function -- no function, library function or builtin of that name is in scope at this call (has_builtin("missing_function") asks without raising)`; `read` 26:1 code 1004; `error "..."` code 2000 source `explicit error` (33:1, 60:5).
- Division is binary (`GbNumber.divide`), refused for a zero divisor.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| ERROR-R01 | :1-11 | read of unbound `missing_value` | print abandoned; error caught | message, `3`, `1`, `1001`, `undefined variable`; then clear |
| ERROR-R02 | :13-17 | `x = 1 / 0` | assignment abandoned | `division by zero` |
| ERROR-R03 | :19-23 | call of undefined function | abandoned | `invalid function call` |
| ERROR-R04 | :25-30 | `read` of missing file | print abandoned | `file operation` |
| ERROR-R05 | :26 | file exists (not in golden) | contents printed, no error | file contents |
| ERROR-R06 | :32-44 | `error "explicit failure"` under goto failed | jump to :36; :34 skipped; jump acknowledges | `explicit failure`; :42 not printed |
| ERROR-R07 | :46-56 | `print failer()` | error propagates out of function; print abandoned | `function error propagated` |
| ERROR-R08 | :58-65 | `error "locked failure"` inside `with lock`, lock file openable | lock created/held/released; error caught after `end with` | `locked failure` |
| ERROR-R09 | :58-61 | lock file cannot be opened | stderr `examples/tmp_error_lock_test.txt: No such file or directory`; body skipped; no error | nothing printed by :62-65 |
| ERROR-R10 | :67-68 | `on error stop` | | `done` |

## 6. External Calls & Error Propagation
See §4/§5; all raises and their catch points are listed. No external processes or network.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected |
|---|---|---|---|
| V00 golden | R01-R04, R06-R08, R10 | base dir with empty `examples/` | stdout bytes of `examples/error_test.out`; lock file exists afterwards |
| V01 | same | same | stderr empty |
| V02 | R05 | `examples/no_such_error_file.txt` = `hello` | `hello` printed after `invalid function call`, no `file operation` line |
| V03 | R09 | base dir WITHOUT `examples/` | stdout lacks `locked failure`; stderr `examples/tmp_error_lock_test.txt: No such file or directory` (reproduced with the interpreter run from `/tmp`) |
| V04 | R01-R08 | individual raises | fields as §4 |
| V05 | R08 | lock after a failing body | lock reacquirable (released) |

## 8. Open Questions, Dead Code & Risks
- DEAD: :34 (`print "not reached"`), :42 (`NOT PRINTED`), :48 (`return 99`).
- The interpreter's perror text for failures other than ENOENT/EACCES is approximated by Java's exception message.
- Column values for unprinted errors are recorded from interpreter observation, not from a golden.
- Java needs no "undefined variable/function" detection: those names are never bound in the source, so the port raises the same located errors at the same statements.
