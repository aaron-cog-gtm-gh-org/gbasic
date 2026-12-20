# Sales decline laboratory — Wave 2

## Identity and interface
`examples/automation_lab/01_sales_decline.bas:18–31`; standalone, ignores arguments, no stdin, files, global state, or service calls. Runs first the planted and then the null population; both reports go to stdout with LF. The only library is `stdlib/fake.bas` (lines 19, 37, 51), reused as `Fake`.

## Records and numeric behavior
Daily rows carry region, store and category text, integer period (0 baseline or 1 current), and binary64 revenue, not Money. Totals add in encounter order, shares use binary division, and dollar/percentage text uses native round followed by string without fixed trailing decimals. `pad` appends spaces and never truncates.

## Rules

| Rule | Source (same path) | Behavior |
|---|---|---|
| SALES-01 | 18–31, 36–64 | Print banner for run A, build seed 4242 with plant; blank line and banner for run B, build seed 77 without plant. Nest four regions, stores 1–3, five categories, days 1–30, periods 0–1. Counter increments once per day and once per period; use lognormal(seed, counter, 1000, 0.5). Only run A's period-1 Northeast/Northeast-2/Outdoor revenue is multiplied by exact decimal 0.55. |
| SALES-02 | 68–96, 205–221 | Sum by period (blank axis or filter means unrestricted); show rounded baseline, current, delta, delta/base × 100. Drill region, store within winner, category within winner, then print the arrow-separated path. |
| SALES-03 | 164–202, 223–248 | Enumerate sorted distinct labels respecting active filter; show delta and delta/global delta × 100, not percent of parent. Compare unrounded share strictly against prior best (initial -999999), preserving first tie; right-pad label to 16, amount to 12. |
| SALES-04 | 98–162 | Deduplicate store/category in row order using concatenated key with pipe. Compute each leaf's delta, saving matching winner; report mean, sample stdev, winner z=(winner-mean)/sd, and sorted minimum delta. Threshold sqrt(2 ln(n)); report worth explaining only if -z strictly exceeds unrounded threshold, else two-line control message. Region parameter is unused. |

## Errors, dependencies and vectors
No local error traps; the internal fixed data gives nonzero denominators and no user-provided parse path. Golden: `GBASIC_PATH=stdlib ./gbasic examples/automation_lab/01_sales_decline.bas`, compare `examples/automation_lab/01_sales_decline.out` byte-exactly; expect empty stderr and status 0. SALES-01/02: 3600 rows per run, 30 planted rows only in A. SALES-03/04: the A path is Northeast → Northeast-2 → Outdoor and clears the threshold, while B names a path but does not clear the threshold; compare the intermediate region/store/category reports against the golden too.
