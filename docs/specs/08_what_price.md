# 08_what_price

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/08_what_price.bas`. Map elasticity uncertainty to an optimal price or refuse the interval.
Dependencies: Decision, Fake, Stats (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/08_what_price.out`.

## Precision and presentation

The printed price is a rounded number, not a Money value. OLS and logarithms yield inexact numbers. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/08_what_price.bas` | Trigger and result |
| --- | --- | --- |
| 08-R01 | 17–35 | Print explanation, then study clearly elastic −2.5, close to edge −1.25, barely elastic −1.15; print conclusion. |
| 08-R02 | 38–67,96–101 | OLS of logq on [logp] with intercept. Read coefficient and standard error at index 1, t quantile(0.975,n−2), interval b±crit×se. Call quantity with parameter/map/model. Print elasticity and interval at two places, unknown as none. Defined: recommended price, low/high, both spreads and amplification. Undefined: REFUSED and why. |
| 08-R03 | 73–78 | Map b≥−1 to unknown; otherwise evaluate exact 10.0 × b divided by (1+b), preserving number kinds until actual non-Money division. |
| 08-R04 | 82–94 | For w=1..52, p=18+between(31,3w,0,1400)/100, shock=(between(97,5w,0,600)−300)/1000, q=40000×exp(b×log(p))×exp(shock). Append log(p) and log(q) in week order. |

## Errors and warnings

No local error trap; library diagnostics propagate. Gate/model refusals are values, not exceptions.
Record native stderr separately from the stdout golden; preserve library warning order and once-per-site semantics.

## Test vectors

1. Run the unmodified default entry point: All three label records in golden; A and B defined, C refused because the interval leaves the model domain.
2. Source-derived branch vector: Boundary b=−1 refuses, exact −1.00000000000000001 still maps; at −2 exact calculation produces inexact 20.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
