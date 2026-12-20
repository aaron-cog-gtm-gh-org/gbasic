# cookbook_social_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Social-science recipes for fixed samples; companion to `docs/cookbook_social_behavioral.md`.
`examples/cookbook_social_test.bas:6` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/cookbook_social_test.bas:157`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/cookbook_social_test.bas:7` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and the seeded in-process PRNG state.
The tracked `examples/cookbook_social_test.out` is an output oracle, not an input.
There is no error trap; the listed invalid statistical inputs return the
value `unknown`, not a runtime error. No located arithmetic warning is
expected on the fixed fixture (stderr is compared separately).

## Types, precision and formatting

Source decimal literals are exact decimal and whole literals exact integers;
use zero-based arrays and named result record fields. Non-Money division,
statistical transforms and other inexact results are binary64.
Rounded fields use the places specified below.
Each print emits a UTF-8 line ending in LF; `string(round(...))` rounds once
(half away from zero) and uses gBASIC numeric display, not fixed-width
padding. `unknown` and booleans have lowercase spelling. Keep labels,
spacing and print order byte-exact.

## Rules and test vectors

Each vector runs the original in-source fixture at its cited lines (including
earlier setup it uses). The output row(s) in the last column refer to the exact
bytes of `examples/cookbook_social_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| SOCIAL-R1 / V1 | `examples/cookbook_social_test.bas:10–29` | Describe integer ages (mean/sample SD to 3 places, unrounded median). Compare decimal independent samples using t (3), p (4) and Cohen’s d (3). One-way ANOVA and eta² on three integer groups (F 3, p 5, eta² 3). Spearman on two integer vectors (rho 3, p 4). | 1–4 |
| SOCIAL-R2 / V2 | `examples/cookbook_social_test.bas:32–39` | Dummy code A/B/C labels; fit decimal response with continuous x and both generated dummy columns; print intercept, first slope and R² (3), then the HC3 slope SE (4). No interaction column is added. | 5–6 |
| SOCIAL-R3 / V3 | `examples/cookbook_social_test.bas:42–51` | For integer binary y, fit logistic on x, compute .95 odds ratios and marginal effects; print predictor OR (3), AME (4), pseudo-R² (3). For integer Likert y, fit ordinal on x; print slope and pseudo-R² (3). | 7–8 |
| SOCIAL-R4 / V4 | `examples/cookbook_social_test.bas:54–61` | Compute Cronbach alpha on fixed integer item rows and nominal Krippendorff alpha on coded rows (3). Compare 90/1000 to 120/1000, print lift (3), p (4), and significance boolean. | 9–11 |
| SOCIAL-R5 / V5 | `examples/cookbook_social_test.bas:64–77` | Seed random stream with exact 7, then do 1000 mediation resamples on the three fixed decimal vectors and print indirect and direct effects (3). Compute moderation at sample mean ± sample SD and at mean, print interaction p (4) and high slope (3). Use effect .5, n=30, alpha .05, two sides for power (3); solve for n at power .8, unrounded. | 12–14 |
| SOCIAL-R6 / V6 | `examples/cookbook_social_test.bas:83–113` | Use two fixed integer follow-up vectors and event indicators (0=censored, 1=event). Print treated KM median (unrounded), survival at 10 (4), logrank chi-square (2) and p (6). Four for-each loops concatenate treated then control times/events; first two loops create matching treatment indicators (1 then 0). Fit Cox and print first hazard ratio (3) and p (5). | 15–17 |
| SOCIAL-R7 / V7 | `examples/cookbook_social_test.bas:116–120` | Pool five exact-decimal effect/variance records with random effects; print estimate (4), I² (1), Q p (4). | 18 |
| SOCIAL-R8 / V8 | `examples/cookbook_social_test.bas:125–143` | Generate 120 rows in six numeric columns. Factors are `(7*i mod 11)-5` and `(3*i mod 13)-6`; weights are 1/.9/1.1 and 1/.8/1.2 with additive .3× centered mod-5 noise at multipliers 1, 2, 4, 3, 5, 6 (in that order). Fit 2 factors with varimax. | 19 |
| SOCIAL-R9 / V9 | `examples/cookbook_social_test.bas:148–156` | For every returned loading row, choose factor 1 iff its absolute loading strictly exceeds factor 0 (tie → 0). Report block=true only if all first three picks match, all last three match, and the blocks differ. Print model ok, block, and summed variance explained (3). | 19 |

## Deliberate exclusions and risks

SOCIAL-V10: for a row with two loadings of equal absolute magnitude, the strict
comparison picks factor 0. A tie in the first otherwise-consistent block
can keep the result true; a tie that splits the second block makes it false.
SOCIAL-V11: immediately after the example, a four-item `stats.sample` from
`[0,1,2,3,4,5]` returns `[4,0,2,3]` without reseeding, proving the seeded
mediation consumes the shared random stream.

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Optimizer outputs can be sensitive to numerical order; compare rendered bytes, not a tolerance.
