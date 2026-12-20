# StatsFrameTest

## Identity & role
Wave 1, `examples/stats_frame_test.bas`; exercises Frame (not Stats), imported at line 22. No program callers.

## Entry contract
`demo(args)` ignores arguments. The four helper functions read their row/frame argument and return one score or Boolean. No user-provided inputs or globals.

## Files, keys & record layouts
Uses UTF-8 CSV files at `examples/tmp_frame_in.csv` and `examples/tmp_frame_out.csv` relative to cwd. Input fields in order are name (string), age (number), zip (string with retained leading zeros), score (decimal number); empty cells infer unknown. Output uses Frame CSV formatting. Both files deleted on normal completion; no locking or recovery.

## Precision, date & quirk notes
Indices are zero-based. Decade computes floor(age/10) × 10. Serialization equality for the initial row round trip is stricter than numeric/frame equality for the second CSV round trip; rewriting 7.0 as 7 need not retain the numeric representation. Group max uses exact integers.

## Business rules & branches

| ID | Source lines | Trigger and result |
|---|---|---|
| SFT-R01 | examples/stats_frame_test.bas:4–19 | Adult iff age ≥18, decade rounded down, group count reads length of age and maximum reads greatest age. |
| SFT-R02 | examples/stats_frame_test.bas:21–35 | Insert Ada/Grace/Alan/Ada with 36/45/17/36, NYC/LA/NYC/NYC. Print shape [4,3], ordered column names, dtypes, first two rows, first converted record and serialization equality true. |
| SFT-R03 | examples/stats_frame_test.bas:37–50 | Select name/age, then independently drop city for same projected output; rename age to years. Filter out 17, derive decades [30,40,10,30] while original has no decade. Fill a's unknown with 0, drop records missing either a or b, coerce numeric strings and map bad to unknown. |
| SFT-R04 | examples/stats_frame_test.bas:52–58 | Remove duplicate Ada; print [3,3]. Sort age ascending to [17,36,36,45]. First-encounter city order NYC then LA; summarize counts [3,1] and max ages [36,45]. |
| SFT-R05 | examples/stats_frame_test.bas:60–63 | Inner join on id: left [1,2,3] versus right [2,3,3] yields ids [2,3,3], names Bob/Cy/Cy and scores 88/90/91. |
| SFT-R06 | examples/stats_frame_test.bas:65–84 | Write header then Ada,36,07030,9.5; Grace,45,10001,empty; Alan,empty,90210,7.0, each with LF. Infer types and print age, zip and score columns. Write inferred frame, warning 2101 about the discarded return; reread and print structural equality true. |
| SFT-R07 | examples/stats_frame_test.bas:86–95 | Print show banner and fixed-width name/age/score table, retaining right padding and blank missing cells. Warn 2101 about the discarded return, delete input then output and end. |

## External calls & error propagation
Frame runs in memory except read_csv/write_csv and show. Builtins `write` and `delete` operate on file-modified paths; no explicit handlers.

## Test vectors

| Vector | Rules | Input and observable output |
|---|---|---|
| SFT-V01 | R01–R07 | Writable examples path, no args: byte-exact stats_frame_test.out, warnings 2101 on stderr for write_csv at 79:5 and show at 88:5, status 0. |
| SFT-V02 | R06–R07 | Isolated working directory with writable examples path; both temporary files absent after completion. |
| SFT-V03 | R06 | No examples directory under cwd: stdout ends after join, stderr reports the failed write at 71:5 and status is 1. |

## Open questions, dead code & risks
The script uses fixed paths; preserve their scope and test with isolated cwd.
The upstream Java Frame spells the text dtype `text`, while native `type`
and the tracked golden spell it `string`; the example adapts that label
without changing the upstream class.
