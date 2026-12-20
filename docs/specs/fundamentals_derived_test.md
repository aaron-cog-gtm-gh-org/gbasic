# fundamentals_derived_test — wave 1

## Identity, entry and I/O
`examples/fundamentals_derived_test.bas:56–60` is an offline demonstration of derived SEC fact metrics. Main ignores arguments and loads `fundamentals`. It reads the AAPL and JPM company-facts JSON fixtures under `examples/fixtures/edgar/` (CIKs 0000320193 and 0000019617), joining physical lines with LF and decoding to records (lines 6–9); no writes or mutation of caller data. Input records have the Company Facts nested taxonomy/tag/unit/facts structure described in [fundamentals](fundamentals.md). Output frames are column maps keyed by `end`, `fp`, and each printed metric. Nothing runs on a remote service.

## Precision, business rules and branches
| Rule | Source lines | Behavior |
|---|---|---|
| DER-R01 | 11–40 | Walk the frame from index zero. Consider only `fp = "FY"`; replace the selected row only when its end string exceeds the current maximum (equal dates keep the first). Defaults: empty end and unknown value. Each series selects independently. |
| DER-R02 | 42–54 | Emit literal `unknown` without coercion or rounding. For ordinary values use native number-to-string; the four-place variant first calls `round(v, 4)`, without zero-padding. |
| DER-R03 | 62–67 | Print AAPL FCF end date, latest operating cash flow and capex from their own series, then FCF. |
| DER-R04 | 69–80 | Print AAPL gross, operating and net margins, total/noncurrent/net debt, then interest coverage, current ratio, net debt/EBITDA, and FCF conversion, in that order. Ratios and margins round; amounts do not. |
| DER-R05 | 82–87 | Print JPM FCF and margins. Missing capex makes FCF unknown; missing operating and gross income makes those margins unknown, but not net margin. |

## External calls and errors
`load_facts` does not catch native file/decoding errors. Calls to `fundamentals.series`, `.fcf`, `.margins`, `.debt` and `.ratios` propagate errors; absent values are not errors. The supplied run prints six lines and exits zero.

## Test seeds
| Vector | Rules | Input and expected output |
|---|---|---|
| DER-V01 | DER-R01–R05 | Tracked AAPL/JPM fixture run; exact `examples/fundamentals_derived_test.out`. FCF is 98767000000, AAPL coverage and JPM gross/op/FCF are unknown, JPM net margin is 0.3127. |
| DER-V02 | DER-R01 | Frame with quarterly-only rows → empty end and unknown. Two FYs with the same latest end → first matching value. |

## Risks
No network, writes, or clock dependencies; file failures are uncaught at the BASIC entry point.
