# EDGAR monitor alerts — Wave 2

## Identity and entry contract
`examples/edgar/monitor_alerts.bas:1–6` is the pure policy used by live `monitor.bas` and offline `monitor_harness_test.bas`. It is not a watch/run/transport loop and has no entry point, global state, filesystem, network, logging, Money, or numeric calculations. Load the integrated Forensics library; caller-owned arrays and records are not mutated.

## Records, rules and output

| Rule | Source (same path) | Trigger and result |
|---|---|---|
| ALERT-01 | 10–25 | `frame(rows)`: for each input filing, append its form, filed, accession, period and items values into five corresponding named columns (in that order). Empty input yields five empty arrays; missing record fields propagate unknown. Date and accession are verbatim text. |
| ALERT-02 | 29–31 | `classify(rows)`: convert the entire rolling input, then return `forensics.events` frame, with upstream event order and default 90-day clustering; do not classify only the latest arrival. |
| ALERT-03 | 35–43 | `severity(kind)`: exact text matches non_reliance and nt_filing return critical; otherwise warning. |
| ALERT-04 | 46–48 | `line(ev,i)`: zero-based row (kind,date,accession,detail); concatenate `kind date acc=accession :: detail`, no terminal LF. |
| ALERT-05 | 51–53 | `key(ev,i)`: concatenate accession, pipe, kind. Caller owns deduplication. |

## Errors and vectors
No catch/rewrite of invalid indexing or upstream errors, no stderr write. `GBASIC_PATH=stdlib ./gbasic examples/edgar/monitor_harness_test.bas` is the synthetic arrivals oracle: one 10-K without event; 8-K 4.02 and NT 10-K route critical; two 5.02 filings produce a rolling warning cluster; prior events are not re-emitted by the harness. Seed ALERT-01/02 with empty rows and with ordered fixture filings; ALERT-03/04/05 with both critical kinds and the cluster kind, asserting exact format and key. The fixture's prefixes, alert queue, seen keys, and print side effects belong to the harness only.
