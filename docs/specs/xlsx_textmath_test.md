# xlsx_textmath_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_textmath_test.bas`](../../examples/xlsx_textmath_test.bas); oracle: [`xlsx_textmath_test.out`](../../examples/xlsx_textmath_test.out). Compare text/math formulas with LibreOffice-computed caches (`tools/make_xlsx_textmath_fixture.sh`).

## 2. Entry contract

No arguments consumed. Writes stdout only, even if the comparison finds disagreements. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

`textmath.xlsx`; use first sheet in declared order, sparse map of `ref` to cached `value`. Column D is the label and E the reported result. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

Missing map entry is `unknown`, distinct from the authored/cached empty strings on MID and T rows. Display uses gBASIC numeric formatting, not raw XML text.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [23–29](../../examples/xlsx_textmath_test.bas#L23) | Open, take first sheet, compare formulas to independent caches. | 65 judged, zero disagreements or unsupported. |
| R2 | [31–35](../../examples/xlsx_textmath_test.bas#L31) | For every note print verdict/reference/formula then computed/cached/blocked_by. | No notes in stock fixture; changed cache demonstrates disagreement output. |
| R3 | [43–46](../../examples/xlsx_textmath_test.bas#L43) | Index every physical cell's value by its A1 reference. | Sparse keys retained. |
| R4 | [48–61](../../examples/xlsx_textmath_test.bas#L48) | Visit rows 2 through 80 inclusive; skip unknown label; substitute `(empty)` for unknown result only; print all other values even an empty string. | Labels/results in unchanged .out, including literal blank MID/T results and absent-label rows after row 66. |

## 6. Calls and errors

`xlsx.open`, `xlsx.sheets`, `xlsx.check`, `xlsx.cells` and `is_unknown` are untrapped; IFERROR expressions themselves catch spreadsheet errors in fixture cells.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R4 | Stock golden covers 65 judged cells; mutate one cache to exercise note printing and remove one cached cell to exercise `(empty)`. |

## 8. Risks and dead code

Notes and translations are evidence from workbook bytes, not values copied from the golden.
