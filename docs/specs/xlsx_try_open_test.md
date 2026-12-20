# xlsx_try_open_test — Wave 0

## 1. Identity and role

Source: [`examples/xlsx_try_open_test.bas`](../../examples/xlsx_try_open_test.bas); oracle: [`xlsx_try_open_test.out`](../../examples/xlsx_try_open_test.out). Process malformed workbooks without aborting and enumerate nested files. `tests/run_xlsx.sh` supplies a fresh corpus directory.

## 2. Entry contract

Read `args[0]` (required scratch-directory path), ignore extras. Do not remove generated corpus; untrapped filesystem errors abort. No PRO/5 parameters or shared string table.

## 3. Files, keys and records

Copy basic.xlsx bytes to good.xlsx and nested/deep.xlsx; write malformed or empty bytes to notazip.xlsx, truncated.xlsx and empty.xlsx; absolute/relative scratch path comes from caller. No PRO/5 channels or IOLIST.

## 4. Precision and quirks

Sort filenames before the first two passes and the final open pass; directory traversal uses a LIFO worklist and lexically sorted entry names.

## 5. Rules and branches

| Rule | Source lines | Trigger and action | Observable result |
| --- | --- | --- | --- |
| R1 | [18–30](../../examples/xlsx_try_open_test.bas#L18) | Seed four direct files. | Valid bytes, empty bytes, ASCII non-ZIP, and PK followed by 03 04 and a suffix. |
| R2 | [33–46](../../examples/xlsx_try_open_test.bas#L33) | Try each sorted name; increment good when ok and inspect actual sheet count, otherwise increment bad. | Good has 4 sheets; totals 1 and 3. |
| R3 | [49–55](../../examples/xlsx_try_open_test.bas#L49) | Inspect failing record then successful record. | false/nothing/nonempty versus true/empty message. |
| R4 | [60–63](../../examples/xlsx_try_open_test.bas#L60) | Retry names in sorted order and replace `try_open` in text with `open`. | Success message empty; malformed three share no-end-of-central-directory error. Does not itself call open. |
| R5 | [70–86,100–114](../../examples/xlsx_try_open_test.bas#L70) | Create nested copy, pop directories until none remain; sort directory entries by name; enqueue folders, collect other records. | Five files across two levels in clean corpus. |
| R6 | [87–95](../../examples/xlsx_try_open_test.bas#L87) | Sort collected paths; count all, then count successful opens. | 5 walked, 2 opened. |

## 6. Calls and errors

`xlsx.try_open` returns `{ok, workbook, message}` on file errors via the same path as `xlsx.open` (`src/modules/xlsx.c:6365–6405`); ordinary copy/write/list/create failures are not trapped. The scratch directory must already exist. Otherwise the first copy exits 1 with no stdout and emits `runtime error at examples/xlsx_try_open_test.bas:24:5: could not copy file: examples/fixtures/xlsx/basic.xlsx -> <scratch>/good.xlsx` on stderr.

## 7. Test vectors

| Vector | Rules | Inputs and expected results |
| --- | --- | --- |
| V1 | R1–R6 | Golden covers both verdicts and directory entry types. Compare raising open and nonraising try on same corrupt file; add an extra deeper file to exercise recursion beyond the printed label. |

## 8. Risks and dead code

The final label always says ‘across 2 levels’ even if pre-existing directories extend the walk.
