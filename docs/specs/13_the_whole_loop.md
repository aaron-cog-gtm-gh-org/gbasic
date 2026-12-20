# 13_the_whole_loop

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/13_the_whole_loop.bas`. Run a seeded synthetic business through finding, decision, gate, outcome and recalibration.
Dependencies: Automation, Decision, Fake, Frame, Insight, Reasoning (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/13_the_whole_loop.out`.

## Precision and presentation

Exact constants, counts and indices; recoveries, revenue and calibration are binary64 after division or generated math. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/13_the_whole_loop.bas` | Trigger and result |
| --- | --- | --- |
| 13-R01 | 23–59,101–121 | Start empty treated/evidence/pending/done, counts 0, rehearsed false. Run month 2 with may_act=false, set rehearsed true, run 3..13 live and report counts. Print first Action’s actual decision, finding, sized quantity, assurance source, policy, authority, rehearsal and result. |
| 13-R02 | 61–99,347–363 | If fewer than two controlled outcomes print no calibration. Else calibrate and print count, three-place estimate and interval, intervention/measure. Catch month 13 leading-cell refusal, print error.message, clear and restore stop. Decide same month 12 finding with invented range and calibrated interval; report assurance, range and source. |
| 13-R03 | 124–196 | Settle first, find, pick first contributor path or dash. Non-clearing returns unchanged (live prints ordinary/none). Clearing evaluates, then calls would with unknown or rehearsal 12/9/2. Preview prints gate decision, need and reason without mutating assignment or invoking executor. Live assign at .3; holdout writes false, increments held, returns. Otherwise execute evaluated Decision; increment acted, set true, append pending and done and print result.ok. Executor returns ok:true and dispatch note. |
| 13-R04 | 204–260 | For pending exactly at m−1, measure recovery since collapse versus the mean recovery of held-back cells with known collapse month <m. Without comparator use as_observation and increment observations; otherwise as_evidence and append. Retain other pending entries. No holdouts gives unknown; non-positive gap gives integer 0, else recovery (today−bottom)/(before−bottom). |
| 13-R05 | 269–328 | Collapse schedule maps each listed cell to its zero-based index +2, other cells unknown. Baseline/before collapse=1, collapse=.42, after=.42+.58×(fraction+wobble). Fraction .62 only if treated true else .24; wobble=(between(31,index×7+m,0,60)−30)/1000. Frame loops cell then p=0,1 then day 1..25, revenue lognormal(909,index×1000+(m−1+p)×40+d,1000,.45)×level. Explain using revenue, baseline 0/current 1/sibling null and repetitions 12. |
| 13-R06 | 330–345,365–419 | Decide with options do nothing cost/benefit 0, manager cost 1500/recovery .62, context revenue maximize/threshold 4000/spend 5000/minimum rehearsal 6. Sizing leading_cell, either sensitivity [0,2] or supplied calibration. Cell order is region North/South/East/West then Outdoor/Apparel/Home/Grocery/Electronics; unknown index falls back to 0; slash separates region/category. f2/f3 print unknown or rounded number, pad never truncates. |

## Errors and warnings

The table identifies trapped errors. Only their message is printed; other failures are not trapped.
Native reports the caught sizing refusal as code 2000, source `explicit error`,
at `stdlib/decision.bas:170:17`. The default run has empty stderr.

## Test vectors

1. Run the unmodified default entry point: Golden covers preview refusal, held and acted branches, ordinary month, controlled calibration and caught sizing refusal.
2. Source-derived branch vector: Assert no preview mutation, unmatched pending retained, uncontrolled observations never enter evidence, and scheduled/ordinary levels.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
