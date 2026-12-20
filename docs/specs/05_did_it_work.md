# 05_did_it_work

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/05_did_it_work.bas`. Compare apparent recovery after a simulated no-op against deterministic holdout.
Dependencies: Automation, Fake, Frame, Insight (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/05_did_it_work.out`.

## Precision and presentation

Native non-Money division is binary64; formatting strips insignificant decimals. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/05_did_it_work.bas` | Trigger and result |
| --- | --- | --- |
| 05-R01 | 17–46 | Initialize per-arm fall/bounce/count to integer zero. For m=2 through 18, select worst contributor and its next-month change. Assign slash-joined path at holdout rate 0.5; treat only on arm treat, otherwise accumulate holdout. Recovery is negative total bounce divided by total fall. |
| 05-R02 | 48–85,151–165 | Print both arms, means (rounded to 0, rendered as numbers, not Money), recovery and treatment-minus-holdout percentage (×100 rounded to one place), prose and blank lines. Pad n to 4, fall to 14, bounce to 15. |
| 05-R03 | 89–119 | Start with first contributor; replace only on strictly smaller change. Next-month lookup returns first matching slash-joined path, otherwise integer 0. Frame uses revenue, period pair m−1/m, region/store/category, sibling null. |
| 05-R04 | 128–149 | Region North/South/East/West, store 1–3, category Outdoor/Apparel/Home, day 1–20, period m−1..m. Increment zero-based cell after its days. Revenue lognormal(7,p×100000+cell×100+d,1000,0.5), pure for the same cell/day/month in either window. No observation is altered by the intervention. |

## Errors and warnings

No local error trap; library diagnostics propagate. Gate/model refusals are values, not exceptions.
Record native stderr separately from the stdout golden; preserve library warning order and once-per-site semantics.

## Test vectors

1. Run the unmodified default entry point: Golden shows apparent treated recovery from a true zero-effect intervention; assert both arms and their difference.
2. Source-derived branch vector: Compare month 2 current rows to month 3 baseline for identical seeded revenue; unknown path returns zero.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
