# pbi_cow_test

## 1. Identity & role

Source: `examples/pbi_cow_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.PbiCowTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local callees. Demonstrates copy isolation on assignment and derivation, contrasted with linked writes.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/pbi_cow_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. Eager recursive copy is permissible here because no storage identity is observed; LINK must retain the actual shared mutable cell. (docs/pbi_design.md, “Phase 3”; src/eval.c:49950–50000).

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/pbi_cow_test.bas:5`, `examples/pbi_cow_test.bas:8–11` | Assign a = base | Overwrite copied scalar name | base, a |
| R02 | `examples/pbi_cow_test.bas:14–17` | Assign b = base | Append y to copied tags | lengths 1, 2 |
| R03 | `examples/pbi_cow_test.bas:20–23` | Assign c = base | Overwrite copied inner.n with 99 | 1, 99 |
| R04 | `examples/pbi_cow_test.bas:26–29` | Assign d = base | Bracket-write copied name | base, d |
| R05 | `examples/pbi_cow_test.bas:32–36` | Derive i1; then mutate proto | Set prototype v to changed proto | orig, changed proto |
| R06 | `examples/pbi_cow_test.bas:39–43` | Derive s1 with linked box | Overwrite box through instance | Both read new |

## 6. Calls & error propagation

Builtins append, len and print; no external calls or traps.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–06 | Authored assignments and derivations | Exact same-stem transcript |
| V02 | 01–06 | Copy nested record and list; mutate copy; update a shared cell through prototype and then through instance | Original nested values stay intact; link visible both ways |

## 8. Open questions, dead code & risks

Copy-on-write mechanics are not observable in this program; line 1–3 commentary explains the optimization.
