# stats_cluster_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Outlier detection, clustering and principal components with fixed numeric matrices.
`examples/stats_cluster_test.bas:7` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_cluster_test.bas:71`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_cluster_test.bas:8` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and the seeded in-process PRNG state.
The tracked `examples/stats_cluster_test.out` is an output oracle, not an input.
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
bytes of `examples/stats_cluster_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| CLUSTER-R1 / V1 | `examples/stats_cluster_test.bas:9,12–17` | Seed the random stream with integer 12345. Compare z-score threshold 2.5 and IQR factor 1.5 on integer observations including 100 at index 6; print index/value, z-score, sample statistics/count and IQR limits. | 1–3 |
| CLUSTER-R2 / V2 | `examples/stats_cluster_test.bas:20–27` | Run K-means on nine two-dimensional points with k=3, max iterations 100; print inertia, iteration count and convergence. Compare adjacent labels within triples; six booleans, not absolute labels. | 4–5 |
| CLUSTER-R3 / V3 | `examples/stats_cluster_test.bas:30–53` | Use distinct-distance data and iterate single/complete/average in order. Iterate all merge rows, writing ` [a,b,d]` with no spaces inside brackets and rounded distance, then cut to 3 and print the labels after the two-space `  cut3` prefix. All loops stop before the sequence length. | 6–11 |
| CLUSTER-R4 / V4 | `examples/stats_cluster_test.bas:56–65` | PCA on ten two-dimensional decimal samples with two components. Print each pair of means, variances, explained ratios, component rows and first three score rows. | 12–19 |
| CLUSTER-R5 / V5 | `examples/stats_cluster_test.bas:68–70` | Reject k=0, PCA components=5 for two dimensions and unsupported ward linkage. Print three labelled `unknown` values; continue after each. | 20–22 |

## Deliberate exclusions and risks

CLUSTER-V6: immediately after the example, a four-item `stats.sample` from
`[0,1,2,3,4,5]` returns `[5,4,3,2]` without reseeding, checking the shared
stream after k-means.

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Do not substitute a library estimate or a rounded comparison for the native output.
