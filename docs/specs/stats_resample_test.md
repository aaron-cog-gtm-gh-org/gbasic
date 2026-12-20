# stats_resample_test

## 1. Identity & role

`examples/stats_resample_test.bas` → `org.gbasic.migration.examples.StatsResampleTest`,
batch `wave-2-05-stats`. Deterministic raw PRNG and statistical sampling, with a local mean callback and observable changes to the shared random stream. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_resample_test.bas:9–10` declares `demo(args)` and loads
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
| R01 | `examples/stats_resample_test.bas:13–18` | Seed 42; consume two binary64 uniform draws rounded to six places, then three inclusive 1…6 integer draws rendered without rounding. | `r1 0.858798`, `r2 0.25246`, `i1 1`, `i2 4`, `i3 2`. |
| R02 | `examples/stats_resample_test.bas:21–22` | Reseed 42 to restart the stream, then consume a uniform draw. | `r1again 0.858798`. |
| R03 | `examples/stats_resample_test.bas:25–31` | Seed 2024. Shuffle [10,20,30,40,50] without modifying the input, then sum the shuffled exact integers. | `shuffle [20,40,10,30,50]`, `orig_intact [10,20,30,40,50]`, `shuffle_sum 150`. |
| R04 | `examples/stats_resample_test.bas:33–36` | Use the same stream to sample 3 without replacement; k=0 returns an empty list and k=9>n returns unknown, neither consuming randomness. | `sample3 [10,40,30]`, `sample0 []`, `sample_over unknown`. |
| R05 | `examples/stats_resample_test.bas:38–40` | Draw eight values with replacement from the continued stream, then show exact length. | `resample8 [10,20,20,50,10,10,20,20]`, `resample_len 8`. |
| R06 | `examples/stats_resample_test.bas:5–7, 43–48` | Seed 99. Bootstrap 3000 means of samples of original size using `avg(xs)=mean(xs)`. Print length; round binary64 mean and sample SD to three places; empty input refuses before sampling. | `boot_n 3000`, `boot_mean 30.155`, `boot_se 6.38`, `boot_empty unknown`. |

## 6. External calls & errors

`shuffle`, `sample`, `resample`, `bootstrap` (`stdlib/stats.bas:739–816`)
share the `seed`/`random`/`random_int` stream. Inputs, seeds and lengths
are exact integers; `random_int` emits whole-valued binary64 and sampled
elements preserve authored type. Arrays stringify compactly with commas
and no spaces. The progress of the shared stream and the unchanged original
array are observable; no external artifacts. No errors are caught or
warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R06 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_resample_test.out`; empty stderr; status 0. |
| V02 | R06 and R02–R05 | Exercise the explicit empty-bootstrap, no-op/overlarge sample, and repeat-seed paths. | The distinctions between `[]` and `unknown`, the original data, and the continued seeded draws are observable. |
| V03 | R01, R06 | Draw one more uniform value after executing lines 13–48. | `0.6932162392976512`, no rounding; the main and library share one random stream. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
