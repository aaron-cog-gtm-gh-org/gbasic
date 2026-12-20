# stats_distribution_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Expanded probability examples with continuous densities and discrete negative binomial.
`examples/stats_distribution_test.bas:6` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_distribution_test.bas:27`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_distribution_test.bas:7` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/stats_distribution_test.out` is an output oracle, not an input.
There is no error trap; the listed invalid statistical inputs return the
value `unknown`, not a runtime error. No located arithmetic warning is
expected on the fixed fixture (stderr is compared separately).

## Types, precision and formatting

Source decimal literals are exact decimal and whole literals exact integers;
use zero-based arrays and named result record fields. Non-Money division,
statistical transforms and other inexact results are binary64.
Rounded fields use six places unless explicitly unrounded.
Each print emits a UTF-8 line ending in LF; `string(round(...))` rounds once
(half away from zero) and uses gBASIC numeric display, not fixed-width
padding. `unknown` and booleans have lowercase spelling. Keep labels,
spacing and print order byte-exact.

## Rules and test vectors

Each vector runs the original in-source fixture at its cited lines (including
earlier setup it uses). The output row(s) in the last column refer to the exact
bytes of `examples/stats_distribution_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| DISTRIBUTION-R1 / V1 | `examples/stats_distribution_test.bas:9` | Uniform bounds (2,8), x=5 and q(.3); print pdf, cdf, quantile. Exact subtraction in widths and exact multiplication/addition for the quantile; quotient is inexact. | 1 |
| DISTRIBUTION-R2 / V2 | `examples/stats_distribution_test.bas:11–19` | Print density/CDF at x and quantile at p for exponential (x=3, rate=.5, p=.7), gamma (x=2, shape=2.5, rate=1.5, p=.9), beta (x=.3, a=2, b=5, p=.8), lognormal (x=2, mu=.5, sigma=.75, p=.6), Weibull (x=1.5, shape=1.5, scale=2, p=.5). | 2–6 |
| DISTRIBUTION-R3 / V3 | `examples/stats_distribution_test.bas:21` | Negative binomial at k=3, r=5, p=.4; print mass, CDF, and unrounded integer quantile at probability .5. | 7 |
| DISTRIBUTION-R4 / V4 | `examples/stats_distribution_test.bas:24–26` | Reversed uniform bounds (8,2), gamma shape=0 and negative-binomial p=1.5 each return unknown; print in order without aborting. | 8–10 |

## Deliberate exclusions and risks

Supplementary vectors extend lines 9, 21 and 24–26:

- DISTRIBUTION-V5: uniform quantile at exact `1.00000000000000001` with bounds
  2 and 8 returns unknown; the `e0` spelling gives inexact `8`. The midpoint
  of exact bounds `0.100000000000000001` and `0.100000000000000003` is
  exact decimal `0.100000000000000002`.
- DISTRIBUTION-V6: for bounds −1 and `9223372036854775807`, the width exceeds
  the exact integer range. At p=.5 the midpoint degrades to inexact
  `4.611686018427388e+18` and emits one warning [2112] at
  `stdlib/stats.bas:4153:27`; reversed bounds return unknown before arithmetic.
- DISTRIBUTION-V7: negative-binomial mass at `k=0,r=0,p=1` returns unknown
  before evaluating logs. With `r=3`, the same p reaches `log(1-p)` and
  raises `log of a non-positive number` at `stdlib/stats.bas:4457:82`
  (1003, status 1 for a standalone uncaught probe). This is not an error
  path of the original fixed example, which tests out-of-range p=1.5.

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Do not substitute a library estimate or a rounded comparison for the native output.
