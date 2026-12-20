# forensics_flags_test

## Identity & role
Wave 2 standalone combined accounting and filing-signal dossier; no incoming library callers. `examples/forensics_flags_test.bas:11–12` loads `stdlib/forensics.bas`.

## Entry contract
`program main(args)` receives an array of strings but ignores it; no stdin, shared state or configurable defaults. Run from the repository root (or a directory with the same fixture paths). Success writes UTF-8 LF-terminated stdout, no stderr, and exits 0. Errors are unhandled: the interpreter reports the original location and call stack on stderr, exits 1 and keeps already printed lines.

## Files, keys & record layouts
Read-only relative fixture references; `read_lines` joined by LF, then `decode` to gBASIC values. No channels, record files, locks, or writes. All four fixtures are under `examples/fixtures/edgar/`: `flags_synthetic_facts.json`, `flags_synthetic_subs.json`, `companyfacts_CIK0000320193.json`, `submissions_CIK0000320193.json`. Facts are Company Facts concept records; submission inputs use parallel form/filed/accession/period/items arrays.

## Precision, date & quirk notes
File dates/periods and detector details are emitted unchanged; counts are exact integers. Only unknown accession is substituted with `-`; an empty period stays empty. Upstream owns rounding in detector detail.

## Exhaustive business rules & branches
| ID | Source | Trigger / operation | Observable result |
|---|---|---|---|
| FLG-R01 | `examples/forensics_flags_test.bas:14–30` | Read synthetic facts then submissions, call default flags, iterate each result. If accession unknown replace local value only. | Header, `kind \| date \| acc=… \| period=… \| detail` per row, then rows count. |
| FLG-R02 | `examples/forensics_flags_test.bas:32–41` | Reuse both records for 10-day call; increment from zero only for kind officer_exodus. | Print window header and matching count. |
| FLG-R03 | `examples/forensics_flags_test.bas:43–59` | Read Apple facts, then SEC submissions; map recent form/filingDate/accessionNumber/reportDate/items to ordered input columns. | Call default flags and print Apple header, submissions scanned and total flags. |
| FLG-R04 | `examples/forensics_flags_test.bas:60–70` | Count each fixed kind in order using string equality; zero rows still produce counts. | Two-space indent then kind and count, starting nt_filing and ending positive_ni_negative_fcf. |

## External calls & error propagation
`stdlib/forensics.bas:659–918`: default 90 days; submissions detectors precede rising-positive accrual, flagged M-score, positive NI/negative FCF. Facts rows have unknown accession. Reads/decode at lines 16–17 precede the first header; reads at lines 46–47 follow the synthetic and window sections. No traps; earlier stdout survives late failure.

## Test-vector seed table
| Vector | Rules | Input and expected output |
|---|---|---|
| FLG-V01 | FLG-R01–04 | Four tracked fixtures: 10 synthetic rows (seven accession strings and three hyphens), 0 clustered at 10 days, Apple 1000 submissions/10 flags and eight fixed counts; `examples/forensics_flags_test.out`. |
| FLG-V02 | FLG-R01–02 | Add 8-K 5.02 dated 2024-05-11: four rows in the 90-day cluster, three in the inclusive 10-day cluster, 11 total synthetic rows at 90 days. |
| FLG-V03 | FLG-R01–03 | Missing synthetic facts: no stdout, read refusal at 16:5. Missing Apple facts: synthetic/window stdout remains, refusal at 46:5. Missing `filings` on Apple submissions: same partial stdout, refusal at 48:12. |

## Open questions, dead code & risks
No deferred adapter or dead executable source.
