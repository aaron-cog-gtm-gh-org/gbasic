# 07_how_much_evidence

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/07_how_much_evidence.bas`. Calibrate a Decision from controlled outcomes at two different distances from break-even.
Dependencies: Automation, Decision, Fake, Reasoning (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/07_how_much_evidence.out`.

## Precision and presentation

Input constants are exact decimal until operations introduce a binary64 division; no rounding before calibration. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/07_how_much_evidence.bas` | Trigger and result |
| --- | --- | --- |
| 07-R01 | 18–54 | Print break-even narrative and run true effect 0.35 at n=2,5,12 and effect 0.15 at n=2,5,12,30, in that order. |
| 07-R02 | 57–90,152–169 | Calibrate evidence; evaluate leading-cell sizing under revenue maximize with threshold/spend limit 5000; options do nothing (cost/benefit 0) and send a manager (cost 2000, recovers estimate). Print estimate/interval at 3 places, recommendation padded to 16, n to 4, and assurance at 2 places (unknown prints unknown). Assurance ≥1 prints DECISIVE; otherwise print NOT DECISIVE then every scale/from/to sensitivity in its returned order. |
| 07-R03 | 95–119 | Rehearse 60 periods with n fires and zero false alarms, spend limit 5000/minimum 12. Execute no-op yielding {ok:true}; at i=1..n generate holdout 0.30+between(555,2i,0,20)/100 and treated holdout+effect+(between(777,3i,0,40)−20)/100. Observe date 2026-0(1+i mod 9)-01, extract controlled evidence in order. |
| 07-R04 | 121–150 | Build validated Decision with recommendation send a manager, EV 500, no required authority, established −16835; linked finding stub Northeast/Outdoor, revenue. Evaluation Finding is subject revenue, baseline 2040764/current 2003269/change −37495, pct −0.018, 60 cells, width 3.53/alpha 0.05/Bonferroni, siblings mean −625/sd 4703/df 58/leave-one-out, clearing z −3.9 for Northeast/Northeast-2/Outdoor and contributor −16835; shares withheld. Provenance recipe 5 (Decision), recipe 1 (Finding). |

## Errors and warnings

No local error trap; library diagnostics propagate. Gate/model refusals are values, not exceptions.
Record native stderr separately from the stdout golden; preserve library warning order and once-per-site semantics.

## Test vectors

1. Run the unmodified default entry point: A all decisive; B n=5 decisive, n=2/12/30 not decisive; use unchanged stdout golden.
2. Source-derived branch vector: Pin controlled sample order and date rollover at i=9.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
