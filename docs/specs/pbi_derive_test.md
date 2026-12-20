# pbi_derive_test

## 1. Identity & role

Source: `examples/pbi_derive_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.PbiDeriveTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local callees. Demonstrates four prototype policies, overrides and nested re-derivation.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/pbi_derive_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. Integer multiplication yields exact integers here. Resets use current seed, not definition-time seed. Override installation follows the inherited reset evaluation and uses a fresh cell (src/eval.c:49950–50000,50094–50157).

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/pbi_derive_test.bas:2–17` | Seed 5 then 7 at derivations | account literals owner=proto, bank=Shared Bank, id=0, scratch=temp; derive a and b | a.id 10, b.id 14, account.id 0 |
| R02 | `examples/pbi_derive_test.bas:19–22` | Assign a.owner only | Copy field isolates owner | Ada, proto |
| R03 | `examples/pbi_derive_test.bas:24–26` | Read presence | Exclude scratch on instance, keep prototype field | false, true |
| R04 | `examples/pbi_derive_test.bas:28–31` | Assign linked bank through a | Update prototype and b | Changed Bank twice |
| R05 | `examples/pbi_derive_test.bas:33–36` | Derive with id=42, label=custom | Replace reset result; add label | 42, custom |
| R06 | `examples/pbi_derive_test.bas:38–48` | Seeds 100, 200, 300 | Embed new engine in car; re-derive motor for each car | 200, 300, 100 |

## 6. Calls & error propagation

Builtins has and print only; `new` here has no constructor. No traps or external calls.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–06 | Authored prototypes, seeds and mutations | Exact same-stem transcript |
| V02 | 01,03–06 | Direct policy probes with counted reset and override of a linked field; nest reset-bearing record | Reset fires before override; exclusion persists; override is independent of link; nested reset reruns |

## 8. Open questions, dead code & risks

No unresolved source decisions or dead executable lines.
