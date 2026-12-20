# stats_correlation_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Rank, partial and categorical correlation; effect sizes for fixed samples.
`examples/stats_correlation_test.bas:6` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_correlation_test.bas:41`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_correlation_test.bas:7` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/stats_correlation_test.out` is an output oracle, not an input.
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
bytes of `examples/stats_correlation_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| CORRELATION-R1 / V1 | `examples/stats_correlation_test.bas:8–23` | Use integer x/z and decimal y, then binary b. In order print Spearman rho/p, Kendall tau/p, partial r/p controlling for z, and point-biserial r/p for b and y. | 1–4 |
| CORRELATION-R2 / V2 | `examples/stats_correlation_test.bas:25–35` | Use integer tables/groups exactly as written: print Cramér’s V/chi-square/unrounded df, Hedges d/g, odds ratio and CI endpoints, eta² and omega². | 5–8 |
| CORRELATION-R3 / V3 | `examples/stats_correlation_test.bas:38–40` | Refuse mismatched Spearman lengths 3 vs 2, three observations for partial correlation, and zero odds-ratio cell. Print `unknown` for each, no exception. | 9–11 |

## Deliberate exclusions and risks

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Do not substitute a library estimate or a rounded comparison for the native output.
