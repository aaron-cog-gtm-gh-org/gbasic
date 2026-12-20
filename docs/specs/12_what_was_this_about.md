# 12_what_was_this_about

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/12_what_was_this_about.bas`. Show why controlled outcomes must identify what they measured.
Dependencies: Automation, Decision, Fake, Reasoning, Stats (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/12_what_was_this_about.out`.

## Precision and presentation

Calibration uses binary64 statistics; exact integer seed/index expressions. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/12_what_was_this_about.bas` | Trigger and result |
| --- | --- | --- |
| 12-R01 | 18–55 | Build 12-outcome manager (effect .35, seed 101) and price-cut (.05, 202) revenue campaigns. Judge separately using calibrate, then compare using deliberately unchecked pool of both. |
| 12-R02 | 57–79,156–168 | For k=6,12,24,60 concatenate two k-outcome campaigns; report n, estimate/interval and width. Unchecked pool takes mean and sample stdev/√n, uses t quantile(.975,n−1), returns level .95. Judge price cut using a fresh 120-outcome pool. |
| 12-R03 | 81–117 | Catch calibration failures independently, print error.message to stdout then clear. First combine different interventions; second combine same intervention but a days_to_pay campaign (n=12, seed 303). Restore stop mode; pool same intervention/measure across seeds 101 and 999 (6 each), and print n/estimate/about. |
| 12-R04 | 126–150 | Build decision/rehearsal (60 periods/n fires/zero false alarms)/context with measure objective, empty thresholds, spend 5000/minimum 12. For i=1..n execute {ok:true}, holdout .30+between(seed,2i,0,20)/100; treated holdout+effect+(between(seed+1,i,0,40)−20)/100. Observe 2026-0(1+i mod 9)-01 and read back evidence. |
| 12-R05 | 170–222 | Judge with revenue-maximize context threshold and spend 5000, baseline option cost/benefit 0, intervention cost 2000/recovers estimate, leading-cell calibration. DO NOT ACT for do nothing, ACT otherwise. Decision fixture EV 500/no required authority/established −16835; full Finding for supplied measure, subject Northeast/Outdoor, sibling null and clearing −3.9, same metrics as recipe 1. |
| 12-R06 | 224–252 | Concat copies a then b in order. f2 returns unknown when missing, f3 rounds to 3; f2 otherwise 2. Pad to minimum width (n 6, intervention 18, recommendation 16). |

## Errors and warnings

The table identifies trapped errors. Only their message is printed; other failures are not trapped.
Native emits one [2102] note at `examples/automation_lab/12_what_was_this_about.bas:224:1`
for the local `concat` shadowing the builtin, even though it is called repeatedly.
Native reports the caught intervention and measure errors as code 2000, source
`explicit error`, at `stdlib/decision.bas:103:17` and `stdlib/decision.bas:96:17`
respectively. Measure mismatch precedes intervention mismatch.

## Test vectors

1. Run the unmodified default entry point: Golden distinguishes false pooled price recommendation from correct separate judgement.
2. Source-derived branch vector: Pin different measure and intervention refusals with native error fields; control pools 12 outcomes.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
