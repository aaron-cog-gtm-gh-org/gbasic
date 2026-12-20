# xlsx_recalc_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_recalc_test.bas`](../../examples/xlsx_recalc_test.bas); oracle: [`xlsx_recalc_test.out`](../../examples/xlsx_recalc_test.out). Recalculate a reversed-order dependency chain on Ledger and isolate a cycle on Circular. Called by `tests/run_xlsx.sh`.

## 2. Entry contract

No arguments consumed. Normal exit deletes `tmp_xlsx_recalc.xlsx`; module and file errors propagate. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

`basic.xlsx` under `examples/fixtures/xlsx/` is read twice. Worksheet cells are keyed by name/address; parts by their ZIP entry names and compared by decoded bytes. Save/reopen uses the named output file. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

Excel formula math is binary numeric; output uses gBASIC number/string conversion. ZIP part comparison is byte-for-byte, not XML canonical equality.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [14–19](../../examples/xlsx_recalc_test.bas#L14) | Open fixture and read Ledger B2, B5, D7 in that order. | 1250.5, 1151.25, 2302.5. |
| R2 | [21–28](../../examples/xlsx_recalc_test.bas#L21) | Set B2 to 1000 and recalc Ledger; update SUM(B2:B3) before its dependent even though D7 precedes B5 physically. | 2 evaluated/changed, no cycles or unsupported; B5=900.75, D7=1801.5. |
| R3 | [30–40](../../examples/xlsx_recalc_test.bas#L30) | Save and reopen; read caches and formula text and recompute for the cache oracle. | B5=900.75 with SUM(B2:B3); D7=1801.5 with B5*2; zero disagreements. The heading literally says formulas ‘do not’. |
| R4 | [42–50](../../examples/xlsx_recalc_test.bas#L42) | Reopen original; for each original entry, print a line only if its bytes differ; compare vendor part separately. | Only xl/worksheets/sheet1.xml changes; vendor identical. |
| R5 | [52–62](../../examples/xlsx_recalc_test.bas#L52) | Recalc Circular: A1 and B1 depend on each other; healthy B2=A2*3 is independent. Evaluate B2 and delete output. | 1 evaluated, 0 changed, 2 circular; 15; output absent. |

## 6. Calls and errors

`xlsx.open`, cell lookup, set, recalc, save, check, parts, part, evaluate and delete are untrapped.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R5 | Golden covers all rules; vary B2 on a fresh copy and assert both computed cells change in dependency order; test unchanged part and cycle paths. |

## 8. Risks and dead code

Comments describe dependence order, not a change of physical sheet order.
