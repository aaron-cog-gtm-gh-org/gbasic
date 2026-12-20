# 02 — Delinquency

**Identity and interface.** Wave 4 standalone `examples/credit_cookbook/02_delinquency.bas` (lines below); no CLI arguments consumed, stdin, files, globals or adapters. Only stdout (UTF-8/LF), empty stderr and status 0 on supplied data. Dates are civil, not instants; counts are exact numbers; no Money in main.

| Rule | Lines | Behavior |
|---|---|---|
| DL1 | 11–26, 54–61 | Unpaid list is Feb/Mar/Apr 1 of 2026. In order, use Feb 2, Mar 2, Apr 2, Apr 15, May 15. Print heading, two spaces + date + three spaces + inclusive due count + fourteen spaces + MBA status padded to 15 + OTS status. Evaluate due count, MBA, then OTS. |
| DL2 | 63–71 | `due_by` counts each unpaid date on or before as_of, including same-day. Empty list yields zero; iteration and comparison errors propagate. |
| DL3 | 28–40 | Print relationship prose and pre-due Jan 15 control for both methods. |
| DL4 | 42–52 | Under resume-next, pass method `whatever` with Apr 1 cutoff; print blank line and `refused: ` plus caught message if an error occurred, clear it, then restore stop. Error is not printed to stderr. |
| DL5 | 73–90 | Date fields evaluated year/month/day in order, month/day padded iff <10; fill appends one space at a time while length < width, never truncates. |

Credit owns MBA missed-installment and OTS day-count rules. Arrays of civil dates are the only data layout. Any uncaught operation/dependency failure is fatal; no warning expected on stock data.

**Vectors:** tracked golden for 1/2/3/3/3 due, statuses differing then converging; before all dates both current; unsupported method refusal; due_by on empty and equality boundaries; fixed gBASIC date fixtures across TZ as in `tests/run_dates.sh`. No external dependencies.
