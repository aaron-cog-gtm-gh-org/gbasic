# Ownership13FTest

## Identity & role
Wave 1, `examples/ownership_13f_test.bas`; demonstrates filing report and delta through Ownership (line 9). No program callers.

## Entry contract
`main(args)` ignores arguments. The local index helper receives read-only array and sought value and returns the first zero-based match or −1; program emits stdout and ends without returning a value.

## Files, keys & record layouts
Relative XML paths `examples/fixtures/edgar/f13_infotable_2026q1_sample.xml` and `examples/fixtures/edgar/f13_infotable_sample.xml` are read via Ownership. No writes. Frame fields consumed are issuer/cusip strings, numeric value/shares; delta adds status, prior_shares, delta_shares, and delta_value. Key is CUSIP.

## Precision, date & quirk notes
The reports are dated 2026-04-08/2026-07-02; 2019-02-14 deliberately selects historical thousands-of-dollars scaling. Amounts and counts in the fixture are exact integers.

## Business rules & branches

| ID | Source lines | Trigger and result |
|---|---|---|
| O13-R01 | examples/ownership_13f_test.bas:8–18 | Report both XMLs, print counts 19 and 17, totals 165332436 and 180807891, and each first holding (Accenture Plc/G1151C101, value and shares). |
| O13-R02 | examples/ownership_13f_test.bas:20–23 | Re-read Q2 with 2019 filing date; print true when column value at index 0 equals modern value times 1000. |
| O13-R03 | examples/ownership_13f_test.bas:25–49 | Compute Q1→Q2. For each row independently count new, exited, changed and unchanged; fixture yields 0/2/16/1. |
| O13-R04 | examples/ownership_13f_test.bas:50–60 | Print only exited rows (Exxon Mobil and Millrose Properties Inc.), then first Accenture index with prior 26380, current 26295, deltas −85 and −1958740. |
| O13-R05 | examples/ownership_13f_test.bas:62–82 | Compare AAA/BBB/CCC against AAA/CCC/DDD with source-provided shares and values. Print current keys first in order, then exited keys: AAA changed (+50/+500), CCC unchanged (0/0), DDD new (+400/+4000), BBB exited (−200/−2000). |
| O13-R06 | examples/ownership_13f_test.bas:84–94 | Scan array from index zero, return immediately on equality; return −1 when exhausted. |

## External calls & error propagation
`report_13f` reads fixtures and `delta` returns new frames; no explicit error handler. Missing Accenture is not handled by the main program before indexing.

## Test vectors

| Vector | Rules | Input and observable output |
|---|---|---|
| O13-V01 | R01–R06 | Run with tracked XMLs and no args; stdout equals ownership_13f_test.out, stderr empty, status 0. |
| O13-V02 | R06 | Search [ABC,ABC,DEF] for ABC then missing XYZ; return 0 and −1, respectively. |
| O13-V03 | R01 | No fixture under cwd: no stdout, stderr reports `xml.reader: could not open 'examples/fixtures/edgar/f13_infotable_2026q1_sample.xml' as XML` at the import's line 59:9, and status is 1. |

## Open questions, dead code & risks
The new status counter never increments on the fixed real pair but new is observable in the synthetic delta.
