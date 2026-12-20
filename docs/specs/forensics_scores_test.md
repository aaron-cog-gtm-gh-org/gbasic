# forensics_scores_test

## Identity & role
Wave 2 standalone accruals and Piotroski worked report; no incoming library callers. `examples/forensics_scores_test.bas:39–41` loads `stdlib/forensics.bas` and `stdlib/fundamentals.bas`.

## Entry contract
`program main(args)` receives an array of strings but ignores it; no stdin, shared state or configurable defaults. Run from the repository root (or a directory with the same fixture paths). Success writes UTF-8 LF-terminated stdout, no stderr, and exits 0. Errors are unhandled: the interpreter reports the original location and call stack on stderr, exits 1 and keeps already printed lines.

## Files, keys & record layouts
Read-only relative fixture references; `read_lines` joined by LF, then `decode` to gBASIC values. No channels, record files, locks, or writes. Reads `examples/fixtures/edgar/companyfacts_CIK0000320193.json` (Apple) and `companyfacts_CIK0000019617.json` (JPM), both Company Facts records. Output frames have parallel columns.

## Precision, date & quirk notes
Use exact year strings; last_idx is end count minus one (no guard). The displayed accrual ratio alone is rounded to six places. Component 0/1 values, scores, and exact numeric ingredients use native compact string formatting; unknown renders as literal `unknown`.

## Exhaustive business rules & branches
| ID | Source | Trigger / operation | Observable result |
|---|---|---|---|
| SCR-R01 | `examples/forensics_scores_test.bas:5–12,43–51` | Read/decode Apple then JPM before output. Select last accrual pair for Apple. | Print current/prior ends, NI/CFO/average assets, accrual ratio. |
| SCR-R02 | `examples/forensics_scores_test.bas:32–37,53–62` | Select last Apple Piotroski pair; `fmt` distinguishes unknown from known value. | Print dates, nine components in three lines and total. |
| SCR-R03 | `examples/forensics_scores_test.bas:14–30,64–68` | For current then prior, scan each series from zero; return first exact matching end with FY, else unknown (missing series or exhaustion). | Print NI/CFO/TA/long-term debt then CA/CL/shares/gross profit/revenue for both dates. |
| SCR-R04 | `examples/forensics_scores_test.bas:70–75` | Select last JPM pair, retain missing gross-profit behavior. | Print CFO, margin, turnover, total; missing margin makes total unknown, not the known other components. |

## External calls & error propagation
`stdlib/forensics.bas:152–186,346–438` owns accruals and the nine component rules/unknown total. `fundamentals.series` supplies raw ingredients. Both fixture failures are at helper line 7 with the corresponding call line 43 or 44. An empty accrual frame refuses before the first line. No traps.

## Test-vector seed table
| Vector | Rules | Input and expected output |
|---|---|---|
| SCR-V01 | SCR-R01–04 | Tracked Apple and JPM: accrual .001458, F-score 8 and JPM 0/unknown/0/unknown; `examples/forensics_scores_test.out`. |
| SCR-V02 | SCR-R03 | Remove selected Apple FY gross-profit observation but retain the concept: absent ingredient and margin become unknown. |
| SCR-V03 | SCR-R01, SCR-R04 | Missing JPM even with Apple valid: no stdout, error stack names call line 44. Valid empty JPM frame: Apple stdout remains, index refusal at 74:39. |
| SCR-V04 | SCR-R01 | Two FY asset rows with 9223372036854775807 and no NI/CFO: [2112] at `examples/../stdlib/forensics.bas:46:19`, approximate mean `9.223372036854776e+18` with unknown NI/CFO, then unknown accrual round refusal at 51:30. |

## Open questions, dead code & risks
No deferred adapter or dead executable source.
