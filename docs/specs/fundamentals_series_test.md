# fundamentals_series_test — wave 1

## Identity, entry and I/O
`examples/fundamentals_series_test.bas:31–43` is an offline demonstration of SEC concept selection and filing deduplication. Main ignores args, loads `fundamentals`, and reads three relative Company Facts JSON fixtures from `examples/fixtures/edgar/`: AAPL 0000320193, JPM 0000019617 and CROX 0001334036. Lines 26–29 join file lines with LF and decode. See [fundamentals](fundamentals.md) for taxonomy and frame layouts. No writes or global inputs.

## Precision, business rules and branches
| Rule | Source lines | Behavior |
|---|---|---|
| SER-R01 | 5–24 | Walk a series frame from index zero; only FY rows whose end string strictly exceeds the running maximum replace end/value. Same-date ties keep the first value. Result record is ordered end, val and defaults to empty end, unknown value. |
| SER-R02 | 43–52 | Iterate revenue, net_income, total_assets in order; within each, AAPL, JPM, CROX in order. Print concept, filer, number of values, latest FY end and raw value (native number rendering, no rounding). |
| SER-R03 | 54–69 | Print deduplicated/as-filed AAPL net income counts. Walk deduplicated frame for end 2007-09-29 and period FY; last matching index wins. Then print that row's value and accession. |
| SER-R04 | 71–73 | Print whether JPM's missing operating_income and AAPL's unknown concept each yield unknown (true). |

## External calls and errors
`fundamentals.series` / `series_as_filed` provide the frames. File, decode or index errors are uncaught. If the FY2007 target row is absent the code attempts indexing with unknown, not a default row. Missing concept data is a return sentinel, not a thrown error. The supplied run exits zero.

## Test seeds
| Vector | Rules | Input and expected output |
|---|---|---|
| SER-V01 | SER-R01–R04 | Tracked AAPL/JPM/CROX fixtures; exact `examples/fundamentals_series_test.out`. FY2007 winning accession 0001193125-10-012091 has value 3495000000; both unknown checks are true. |
| SER-V02 | SER-R01 | Quarterly-only frame → empty end and unknown; equal FY end dates → first matching value. |

## Risks
The dedup proof expects one specific FY2007 record; it is intentionally fixture-bound.
