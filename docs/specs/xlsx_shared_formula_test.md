# xlsx_shared_formula_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_shared_formula_test.bas`](../../examples/xlsx_shared_formula_test.bas); oracle: [`xlsx_shared_formula_test.out`](../../examples/xlsx_shared_formula_test.out). Read, evaluate and recalculate a shared-formula column fill; fixture oracle pinned in same-stem golden.

## 2. Entry contract

No arguments consumed; no output file. Open/evaluation errors are untrapped. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

`shared.xlsx`, sheet `Filled`; `C:G` contain shared groups with anchors at row 2 and continuations through row 6. Groups are keyed by `si` within the sheet; cells by A1 reference. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

Shift relative row and column independently; preserve `$` before its corresponding component and ignore A1-like text inside quoted literals.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [24–31](../../examples/xlsx_shared_formula_test.bas#L24) | Open and print translated formulas for C2,C3,C6. | A2*$B$1, A3*$B$1, A6*$B$1. |
| R2 | [33–39](../../examples/xlsx_shared_formula_test.bas#L33) | Print formula, independent evaluation and cached value for C2 through C6. | 20 through 60 by tens for both values. |
| R3 | [41–46](../../examples/xlsx_shared_formula_test.bas#L41) | For D2,D4,D6 print concatenation with a literal reference-like string. | A2, A4, A6 each followed by &"A1". |
| R4 | [48–54](../../examples/xlsx_shared_formula_test.bas#L48) | For E2,E4,E6 print independently mixed anchoring. | $A2+A$1, $A4+A$1, $A6+A$1. |
| R5 | [56–60](../../examples/xlsx_shared_formula_test.bas#L56) | For F2,F4,F6 print both translated range endpoints. | SUM(A2:A3), SUM(A4:A5), SUM(A6:A7). |
| R6 | [62–76](../../examples/xlsx_shared_formula_test.bas#L62) | Check every formula against caches; recalc; inspect C6. | 25 agree, 0 disagree; 25 evaluated, 0 changed; C6 stays 60. |

## 6. Calls and errors

`xlsx.open`, `xlsx.cell`, `xlsx.evaluate`, `xlsx.check` and `xlsx.recalc` are untrapped.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R6 | Golden covers all rules; assert continuation evaluation on edited input to distinguish evaluation from cache echo. |

## 8. Risks and dead code

Recalc is in-memory; the program does not rewrite the fixture.
