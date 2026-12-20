# stats_timeseries_test

## 1. Identity & role

`examples/stats_timeseries_test.bas` → `org.gbasic.migration.examples.StatsTimeseriesTest`,
batch `wave-2-05-stats`. Moving averages, differencing, correlations and exponential-smoothing forecasts over fixed integer time series. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_timeseries_test.bas:7–8` declares `demo(args)` and loads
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
| R01 | `examples/stats_timeseries_test.bas:10, 13–14` | Use the 15-member array a, trailing SMA window 3. Print index 1 unrounded (insufficient history), then 2,4,14 rounded. | `sma3 unknown 2.666667 3.333333 8.333333`. |
| R02 | `examples/stats_timeseries_test.bas:17–18` | Recursive EWMA with alpha=0.3. Print indices 0,1,4,14. | `ewma 3 2.4 3.1212 7.384034`. |
| R03 | `examples/stats_timeseries_test.bas:21–22` | Difference once; print length and entries 0,1,13. | `diff1 len 14 -2 3 2`. |
| R04 | `examples/stats_timeseries_test.bas:25–28` | ACF and PACF to lag 5 (inclusive), print ACF entries 0,1,3,4; PACF entries 0,1,4,5. | `acf 1 0.259387 0.233413 -0.233333`, `pacf 1 0.259387 -0.382984 0.004706`. |
| R05 | `examples/stats_timeseries_test.bas:31–33` | SES alpha=0.3, horizon 2; print level[14], fitted[1,2], SSE, and both forecasts. | `ses level 7.384034 fit12 3 2.4`, `ses sse 98.168999 fc 7.384034 7.384034`. |
| R06 | `examples/stats_timeseries_test.bas:36–39` | Holt uses (10,12,14,16,18,20), α=0.5 β=0.3 horizon 3; print final level and trend followed by forecast. | `holt level 20 trend 2`, `holt fc 22 24 26`. |
| R07 | `examples/stats_timeseries_test.bas:42–46` | Additive Holt–Winters uses the 16-member seasonal series, α=0.5 β=0.3 γ=0.2 period 4 horizon 4; print final level/trend, all forecasts and fitted[4,5]. | `hw level 31.49398 trend 0.408823`, `hw fc 17.2285 27.325824 37.558288 47.890753`, `hw fit 10.5 21.975`. |
| R08 | `examples/stats_timeseries_test.bas:49–52` | SMA window 0; EWMA alpha 1.5; 20 ACF lags for 15 data; seasonal period 10 cannot initialize two full seasons with 16 data. | `guard_sma unknown`, `guard_ewma unknown`, `guard_acf unknown`, `guard_hw unknown`. |

## 6. External calls & errors

`sma`, `ewma`, `diff`, `acf`, `pacf`, `ses`, `holt`, `holt_winters`
(`stdlib/stats.bas:3550–3886`) return arrays or forecast records with
zero-based indexing. Inputs are exact integers or authored exact decimals;
all printed statistics round to six places except unrounded `sm[1]` and
difference length. No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R08 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_timeseries_test.out`; empty stderr; status 0. |
| V02 | R08 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
