# stats_dist_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Student t, chi-square, F, binomial and Poisson probability examples.
`examples/stats_dist_test.bas:6` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_dist_test.bas:57`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_dist_test.bas:7` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/stats_dist_test.out` is an output oracle, not an input.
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
bytes of `examples/stats_dist_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| DIST-R1 / V1 | `examples/stats_dist_test.bas:10–20` | Student t: density at 0/2 (df 10), CDF at 2/−1.5/0 (df 10/5/7); .975/.025/.5 quantiles at df 10; CDF→quantile round trip at 1.3/df 8; df=0 and p=1.5 refuse as unknown. | 1–11 |
| DIST-R2 / V2 | `examples/stats_dist_test.bas:23–29` | Chi-square: density at (2,3), CDF at (7,3) and the zero boundary (0,3); quantile at (.95,3), (.05,10), (.5,1); refuse k=0. | 12–18 |
| DIST-R3 / V3 | `examples/stats_dist_test.bas:32–37` | F: density (1,5,10), CDF (3,5,10), quantiles (.95,5,10) and (.99,2,20); negative support returns 0; zero numerator df refuses. | 19–24 |
| DIST-R4 / V4 | `examples/stats_dist_test.bas:40–47` | Binomial: mass at 3, 0 and 10 of 10 at p=.5; CDF at (3,10,.5) and (6,20,.3); integer quantiles at (.5,10,.5) and (.95,20,.3); invalid p=1.5 refuses. | 25–32 |
| DIST-R5 / V5 | `examples/stats_dist_test.bas:50–56` | Poisson: mass at 2 and 0 with rate 3; CDF at (2,3) and (8,10); integer quantiles at (.5,3), (.95,10); negative rate refuses. | 33–39 |

## Deliberate exclusions and risks

Supplementary vector DIST-V6 extends lines 42 and 50–51: binomial mass at
`k=n=2147483648,p=1` returns integer `1`. Poisson mass at lambda zero and
`k=0.999999999999999999` returns integer `1` (exact floor zero); spelling
the same text with `e0` instead gives binary64 input and integer `0`.
The native fixture and warning/status checks are in the batch evidence.

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Do not substitute a library estimate or a rounded comparison for the native output.
