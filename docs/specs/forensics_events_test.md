# forensics_events_test

## Identity & role
Wave 2 standalone submissions-only filing event demonstration; no incoming library callers. `examples/forensics_events_test.bas:6–7` loads `stdlib/forensics.bas`.

## Entry contract
`program main(args)` receives an array of strings but ignores it; no stdin, shared state or configurable defaults. Run from the repository root (or a directory with the same fixture paths). Success writes UTF-8 LF-terminated stdout, no stderr, and exits 0. Errors are unhandled: the interpreter reports the original location and call stack on stderr, exits 1 and keeps already printed lines.

## Files, keys & record layouts
Read-only relative fixture references; `read_lines` joined by LF, then `decode` to gBASIC values. No channels, record files, locks, or writes. `examples/fixtures/edgar/flags_synthetic_subs.json` is a column frame: form/filed/accession/period/items; `events` returns kind/date/accession/period/detail columns.

## Precision, date & quirk notes
Use ISO date strings as returned. Row counts are integers. Report rows are grouped by detector, not reordered by date; period is not printed. Window default is 90 days; 10 is explicit.

## Exhaustive business rules & branches
| ID | Source | Trigger / operation | Observable result |
|---|---|---|---|
| EVT-R01 | `examples/forensics_events_test.bas:9–19` | Decode frame, classify, loop from zero while i < count(kind). | Heading, each kind/date/accession/detail joined with fixed separators, then row count; zero hits skip the loop. |
| EVT-R02 | `examples/forensics_events_test.bas:21–24` | Run the same frame with 10-day window. | Heading and row count with literal ` (cluster dissolved)`; this wording does not depend on the value. |
| EVT-R03 | `examples/forensics_events_test.bas:26–36` | Classify one 8-K filed 2026-07-04, accession 0000000000-26-000042, empty period, items `4.02,9.01`. | Fire-alarm heading then first hit's kind/detail. |

## External calls & error propagation
`stdlib/forensics.bas:659–827,921–926` owns NT, amendment, item 4.01/4.02, and inclusive 5.02 clustering (self counts, at least two). Missing/malformed input refuses at source line 10 before output. No traps.

## Test-vector seed table
| Vector | Rules | Input and expected output |
|---|---|---|
| EVT-V01 | EVT-R01–03 | Tracked synthetic fixture: seven 90-day hits, four 10-day hits, final `non_reliance`; byte oracle `examples/forensics_events_test.out`. |
| EVT-V02 | EVT-R01–03 | Valid empty frame: `rows: 0` in both sections, independent fire alarm still prints. |
| EVT-V03 | EVT-R01 | Missing fixture or `{\n`: read/decode refusal at 10:5 before stdout; an NT filing with no filed/accession entries refuses at `examples/../stdlib/forensics.bas:738:37` before indexing accession. |

## Open questions, dead code & risks
No deferred adapter, network traffic or dead executable source.
