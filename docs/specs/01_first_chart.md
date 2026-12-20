# 01_first_chart — A chart is a string

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/01_first_chart.bas`](../../examples/chart_cookbook/01_first_chart.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`01_first_chart.out`](../../examples/chart_cookbook/01_first_chart.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:9–21); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

One ordinary file: `examples/chart_cookbook/tmp_first.svg` relative to the working directory, not the source directory (:17). It is written/truncated, stat'ed, then deleted (:18–20); no record files or keys.

## 4. Precision, date & quirk notes

`left` and `len` count characters; `file_size` counts bytes. The fixture SVG is ASCII, so both counts are 1734. No newline is added to the file.

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :9–12 | Start | Load chart; pair integer x values [1, 2, 3, 4, 5] with y [3, 5, 4, 7, 6] in order and render one complete SVG. | None yet. |
| R02 | :14–15 | Render returns | Print the first 44 characters and the length of the whole string. | `<svg xmlns="http://www.w3.org/2000/svg" widt` then `1734 chars of SVG in total`. |
| R03 | :17–21 | After prefix and length | Make a file reference, overwrite its contents with the SVG, stat the byte size, print it, then delete the file. | `saved: 1734 bytes`; path absent at exit. |
| R04 | :18–20 | File operation fails | Abort at the failed operation; no retry or cleanup handler. | Prior stdout remains; no size line on a write/stat failure. |

## 6. External calls & error propagation

At :10 load `chart` from `../../stdlib/chart.bas` relative to this source. `line_xy` wraps `line` with columns `x` and `y` (`stdlib/chart.bas:1542–1552`). `left`, `len`, `string`, and `print` do string length/prefix and display; `write`, `file_size`, `delete` can raise a located runtime error (exit 1) without a stack trace.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R03 | Cookbook directory exists; no target file | Exact golden stdout; empty stderr; exit 0; target deleted. |
| V02 | R01–R03 | Target is an oversized regular file | Same result: write truncates before size is read; target deleted. |
| V03 | R02,R04 | Missing parent (and, separately, target is a directory) | First two stdout lines only; located write error at :18:5 with OS reason `No such file or directory` / `Is a directory`; exit 1. |

## 8. Open questions, dead code & risks

Only :1–7 are comments. The fixed path is deliberately overwritten and removed, so run side-effect tests in an isolated working directory.
