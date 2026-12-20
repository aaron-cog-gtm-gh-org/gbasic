# Scoring — Wave 2

## Identity and entry
`stdlib/scoring.bas:23–476`; read-only in-memory arrays and ordered records. Exports orientations, bin_numeric, bin_categorical, woe_table, woe_of, auc, ks, scaling, points_of, log_odds_of and psi. No files, channels, global variables, printing or side effects. Imports Stats (line 23); these exports use native scalar/array builtins.

## Rules

| Rule | Lines | Contract |
|---|---|---|
| SC-01 | 32–75 | Orientations, in order: good_bad, bad_good. Outcomes must be a nonempty array, each 1/true (bad) or 0/false (good); reject first invalid row (1-based) or absent class. |
| SC-02 | 84–126 | Check length first, then outcomes then nonempty cuts and strictly increasing thresholds. Label `< edge`, `low to < high`, `>= edge`, `(missing)`. Exact numeric comparisons; equality advances to next bin. Unknown and nothing collect in final missing bin. |
| SC-03 | 132–196 | Check length, outcomes, nonempty groups, label/values present, no duplicate label (in supplied order). Assign first matching group; refuse unmatched row with value and one-based index. Count goods and bads per declared label, drop empty bins, return label/goods/bads/n. |
| SC-04 | 207–271 | Refuse missing bins/spec/orientation in order; validate orientation, default absent smoothing zero and reject nonnumeric/negative. Add smoothing per bin/class to denominators and counts. Refuse nonpositive totals, then first empty smoothed cell (goods before bads). dist_good=g/total_good, dist_bad=d/total_bad, woe=ln(dist_good/dist_bad), negate for bad_good; IV sums unflipped log ratio times difference. Return orientation/smoothing/rows/iv/goods/bads, rows preserve original counts, raw bad_rate and IV part. |
| SC-05 | 275–283 | First matching table row's WOE; absent label is an explicit refusal. |
| SC-06 | 297–352 | Check lengths/outcomes; stable ascending indexed insertion sort, equal scores share average 1-based rank. AUC=(good rank sum−ng(ng+1)/2)/(ng×nb). Return auc, gini=2×auc−1, reversed iff auc<0.5, goods/bads. |
| SC-07 | 358–394 | Check lengths/outcomes then stable ascending indices; update running cumulative class fractions one row at a time. Return largest absolute gap with first score achieving a strict maximum. |
| SC-08 | 401–431 | Spec record with base_score, base_odds, pdo in validation order; odds must be positive and pdo nonzero. factor=pdo/ln2; offset=base_score−factor×ln(base_odds); points=offset+factor×log_odds; inverse=(pts−offset)/factor. Negative pdo not refused. |
| SC-09 | 438–474 | Equal band count, positive totals, positive proportion per band. In order, sum (actual/ta−expected/te)×ln((actual/ta)/(expected/te)); return total, parts, thresholds caption and note stable below 0.10, some shift from 0.10, large shift from 0.25. |

Counts/sums use exact integers or decimals subject to native [2112] overflow; division and log use binary64. Errors use source `error` statements (no traps). Caller controls display. Native oracle: `./tests/run_scoring.sh` (semantics, orientation, independent brute-force AUC and pipeline). Seed SC-01–03 with mismatched lengths and all-bad, exact boundary and missing row, overlapping categories and uncovered row; SC-04–05 same empty bin with and without smoothing, both orientations on equal data and an absent lookup; SC-06–07 tied/inverted ranks and stable tied KS order; SC-08 missing/zero fields and 650 points at base odds 20; SC-09 identical distributions and a zero band.
