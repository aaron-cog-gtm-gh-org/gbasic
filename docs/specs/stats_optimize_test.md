# stats_optimize_test

## 1. Identity & role

`examples/stats_optimize_test.bas` → `org.gbasic.migration.examples.StatsOptimizeTest`,
batch `wave-2-05-stats`. Derivative-free Nelder–Mead minimization and two noiseless curve fits; callbacks are local function values. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_optimize_test.bas:25–26` declares `demo(args)` and loads
`../stdlib/stats.bas`. Arguments and stdin are unused; no caller inputs,
mutable parameters, global session fields or external fixtures are required.
Normal termination is status 0 with empty stderr.

## 3. Files, keys & record layouts

No data files, channels, keys, locks, or persistent writes. The library load
is source resolution only; Java uses the integrated `Stats` class. Numeric
arrays and records are in-memory values (specific fields below).

## 4. Precision & formatting

Preserve authored integer and decimal kinds with `GbNumber`; inexact
statistics use binary64. Explicit `round` is part of the source expression,
followed by native `string` rendering (shortest binary64 text or exact decimal
text, no fixed zero padding). Each label and its values form one LF-terminated
stdout line. No currencies, date conversions or locale-dependent formatting.

## 5. Rules & branches

| Rule | Source lines | Trigger, calculation and order | Observable output |
| --- | --- | --- | --- |
| R01 | `examples/stats_optimize_test.bas:9–13, 29–30` | Evaluate (1−p[0])²+100(p[1]−p[0]²) with binary/exact dispatch as dictated by the current p; ignore ctx. Minimize from exact decimals (−1.2,1.0) with max_iter=2000 and unknown context. Round parameters to 4; render converged as a boolean. | `rosen p 1 1 conv true`. |
| R02 | `examples/stats_optimize_test.bas:16–18, 33–41` | Loop i=0…9 until i equals length, appending 2.5×exp(−0.4×x)+0.5. Fit a×exp(−b×x)+c from (1.0,1.0,1.0). | `expfit p 2.5 0.4 0.5 r2 1`. |
| R03 | `examples/stats_optimize_test.bas:21–23, 44–52` | Loop i=0…10 then stop; append 10/(1+exp(−1×(x−5))). Fit L/(1+exp(−k×(x−x0))) from (8.0,0.5,4.0). | `logfit p 10 1 5 r2 1`. |
| R04 | `examples/stats_optimize_test.bas:55–56` | Empty initial simplex vector (unknown opts/ctx); mismatched fit observations (x length 2, y length 1). | `guard_opt unknown`, `guard_fit unknown`. |

## 6. External calls & errors

`optimize` (`stdlib/stats.bas:5721–5869`) accepts a two-argument objective,
initial vector, options record or unknown, and opaque context. Defaults are
`400 * len(initial)` iterations and tolerance `pow(10, -12)`; the initial
simplex steps by 0.05 relative to a nonzero coordinate or uses 0.05 for zero
(`stdlib/stats.bas:5722–5749`). `curve_fit` (`stdlib/stats.bas:5871–5904`)
calls the two-argument model with scalar x and a trial parameter vector.
It minimizes squared residuals using default optimizer options; R² is
`1 - SSE/SST` for positive SST, otherwise 1. Fit params are printed at
4 places and R² at 6. `exp` and division return binary64; initial decimals
and pre-exp arithmetic retain their authored kinds. No errors are caught
or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R04 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_optimize_test.out`; empty stderr; status 0. |
| V02 | R04 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
