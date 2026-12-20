# xlsx_write_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_write_test.bas`](../../examples/xlsx_write_test.bas); oracle: [`xlsx_write_test.out`](../../examples/xlsx_write_test.out). Exercise byte-preserving Office part round trips and typed edits without recalculating formulas.

## 2. Entry contract

No arguments consumed. `tmp_xlsx_roundtrip.xlsx` and `tmp_xlsx_edited.xlsx` are deleted after reporting. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

`basic.xlsx` has 11 ZIP parts keyed by member name; Ledger edited at B2, A1 and B6; raw vendor XML is never interpreted. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

B2 input `9999.99` is an authored decimal; persist as numeric XML text. A1 uses text and B6 boolean. The oracle is inflated entry bytes, not compressed container bytes.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [18–28](../../examples/xlsx_write_test.bas#L18) | For each part in first workbook, compare bytes in second; append name only when different. | Original entry order retained. |
| R2 | [31–41](../../examples/xlsx_write_test.bas#L31) | Open source, save unmodified, reopen; test positive size and part count/diff. | true, 11 parts, zero changed. |
| R3 | [43–57](../../examples/xlsx_write_test.bas#L43) | Reopen source, edit B2=9999.99, A1=Renamed, B6=false, save/reopen. Print three reads and B5 formula/cache. | 9999.99, Renamed, false; SUM(B2:B3), 1151.25. |
| R4 | [59–66](../../examples/xlsx_write_test.bas#L59) | Diff edited against freshly opened source; print differences and vendor equality. | Only xl/worksheets/sheet1.xml, vendor equals. |
| R5 | [68–80](../../examples/xlsx_write_test.bas#L68) | Print whether B5 still has a formula; delete both outputs. | true and neither output remains. |

## 6. Calls and errors

`xlsx.open`, `save`, `parts`, `part`, `cell`, `set` and delete are untrapped. Actual formula overwrite refusal is isolated in `tests/run_xlsx.sh`; runtime wording in `src/modules/xlsx.c:6965–6966`.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R5 | Golden covers all rules; test setting B5 fails with source message and leaves formula/cache intact. |

## 8. Risks and dead code

The heading mentions refusal but this program never attempts that invalid write.
