# xlsx_workbook_recalc_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_workbook_recalc_test.bas`](../../examples/xlsx_workbook_recalc_test.bas); oracle: [`xlsx_workbook_recalc_test.out`](../../examples/xlsx_workbook_recalc_test.out). Distinguish stale sheet-scoped recalculation from workbook-wide topological evaluation.

## 2. Entry contract

No arguments consumed. Named output deleted on normal completion; errors propagate. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

`chain.xlsx`: sheets Out, Mid, Inputs, Cycle, Cycle2 in declared order; dependency keys are sheet plus reference. Serialize to `tmp_xlsx_wbrecalc.xlsx` then reopen. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

A sheet-scoped recalc reads external sheet caches, not formulas. Workbook traversal includes cross-sheet range endpoints and reports cycles without iteration.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [23–28](../../examples/xlsx_workbook_recalc_test.bas#L23) | Open, show declared order and cached Inputs, Mid, Out A1. | Out, Mid, Inputs, Cycle, Cycle2; 10, 20, 21. |
| R2 | [30–37](../../examples/xlsx_workbook_recalc_test.bas#L30) | Set Inputs A1=100; recalc only Out; show Out A1. | Still 21 because Mid remains 20. |
| R3 | [39–49](../../examples/xlsx_workbook_recalc_test.bas#L39) | Recalc all sheets; Mid depends on Inputs; Out A1 and B1 depend on Mid, with B1 additionally reading Mid A2=5 and Inputs A1. | 4 evaluated, 4 changed, 2 circular; Mid 200; Out 201 and 305. |
| R4 | [51–56](../../examples/xlsx_workbook_recalc_test.bas#L51) | Cycle A1 and Cycle2 B1 depend on each other; show independent Cycle B1=Inputs!A1*3. | 300. |
| R5 | [58–69](../../examples/xlsx_workbook_recalc_test.bas#L58) | Save/reopen; print Out and Mid A1 cached values and formulas; delete output. | 201 and Mid!A1+1; 200 and Inputs!A1*2; output absent. |

## 6. Calls and errors

`xlsx.open`, `sheets`, `cell`, `set`, both `recalc` forms, `save`, and delete are untrapped.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R5 | Golden exercises stale cross-sheet value and wide refresh; change input again and check range and cycle counters independently. |

## 8. Risks and dead code

Save does not recalculate by itself.
