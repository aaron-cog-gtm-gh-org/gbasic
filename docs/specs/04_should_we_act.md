# 04_should_we_act

## Identity and role

Wave 3 batch 01. Source: `examples/automation_lab/04_should_we_act.bas`. Gate a year’s coarse and fine replay, then report rehearsal/authority decisions.
Dependencies: Automation, Decision-shaped Reasoning records, Fake, Frame, Insight (the loaded native libraries and their integrated Java counterparts).

## Entry contract

Standalone `program main()`; no parameters, stdin, environment inputs, or mutable globals.
All inputs and defaults are the literals and deterministic simulated fixtures below.
Counts and seeds are integers, names and dates are strings, verdict flags are booleans,
and library values are ordered records/arrays with distinct unknown and nothing.
Normal completion exits 0. Output is UTF-8 stdout with a trailing LF per print.

## Files and record layout

No data files, external services, or real-world dispatch. The rules specify constructed
records. The observable side effects are the report and, when applicable, in-memory
assignment, executor results, or evidence. Oracle: `examples/automation_lab/04_should_we_act.out`.

## Precision and presentation

Exact counts and decimal constants; generated revenue is binary64. Padding uses spaces to a minimum width.

## Rules

| Rule | Source lines in `examples/automation_lab/04_should_we_act.bas` | Trigger and result |
| --- | --- | --- |
| 04-R01 | 17–36 | Replay with 1 store and 3 categories, then 3 stores and 5 categories. Regions North, South, East, West; categories Outdoor, Apparel, Home, Grocery, Electronics (coarse takes first three). Print explanations and both rows. |
| 04-R02 | 38–61,64–85 | Build rehearsal from fine fires/false alarms, 12 periods, missed 0. Spend limit 5000 and 12-period minimum; approval is regional director, 2026-09-02. Show within/unrehearsed, within/rehearsed, beyond/unapproved, beyond/approved. Decision is restock and promote; EV 7497, leading cell −16835 and authority reason cost 15000 exceeds the spend limit of 5000. Gate uses would only; truth selects acts else REFUSED. Label width 42, verdict 9. |
| 04-R03 | 88–106 | For months 1 through 12, remember search cell count; only clearing findings fire. At month 7 mark caught, otherwise increment false alarms. |
| 04-R04 | 108–139 | Iterate region/store/category/day 1–30/period m−1 then m; increment row counter from zero before each row. Revenue lognormal(2026,p×1000000+i,1000,0.5) times 0.45 exactly at p=7, North-1, Outdoor. Compare revenue between periods using sibling null, dimensions region/category for 1 store, otherwise region/store/category. |
| 04-R05 | 141–153 | Output two leading spaces and minimum widths 22 for label, 7 for cells and fires, 21 for caught; no clipping. Append false alarms and newline. |

## Errors and warnings

No local error trap; library diagnostics propagate. Gate/model refusals are values, not exceptions.
Native emits one [2102] warning before execution: the local `show` at
`examples/automation_lab/04_should_we_act.bas:141:1` shadows the imported `frame.show`
(`stdlib/frame.bas:860`). The local routine still executes for both rows.

## Test vectors

1. Run the unmodified default entry point: Coarse: 12 cells, one false alarm, not caught. Fine: 60 cells, one fire, caught, zero false alarms.
2. Source-derived branch vector: Gate verdicts REFUSED/acts/REFUSED/acts; no dispatch in any case.

## Dead code and open risks

Prose comments are non-executable. There are no adapter-dependent entry paths.
