# 01 — The status table

**Identity and interface.** Wave 4, `examples/credit_cookbook/01_the_status_table.bas` (line references below). Standalone, no inputs, files, adapters, globals or persistent mutations. Dates are civil, strings case-sensitive, counts exact, amounts USD Money. stdout is UTF-8/LF; ordinary completion is status 0 and empty stderr.

| Rule | Lines | Behavior |
|---|---|---|
| ST1 | 20–43, 71–87 | Build USD 12000 amortized loans at exact decimal 0.09, 24 terms, fees/interest/principal waterfall, 30/360. L1/L2/L3 open Jan 1 with 11/3/11 payments; L4–L6 open Apr 1 with 8 each. `entry` computes due once, then adds monthly payment events k=1..count. Observe with MBA on each first-of-month Jan–Dec inclusive (despite the month-ends comment). |
| ST2 | 45–50 | Validate all rows with `credit.check` before printing the count and denominator explanation. Pre-origination loans contribute no rows. |
| ST3 | 52–59, 100–106 | Iterate table in returned order, print only Dec 1 rows with two leading spaces, ID, two spaces, right-pad status to at least 14, then Money display at minor-unit precision. |
| ST4 | 61–69, 89–98 | Iterate same table, print only L2 with ISO-shaped civil date and status. Month and day each pad to two digits iff less than ten. |

In-memory layouts: `{id:string, loan:record, events:array}`; events `{on:date, kind:"payment", amount:Money}`; observed rows `{id, opened:date, as_of:date, status:string, balance:Money}`. Lending constructs loans and payment amounts; Credit observes and validates. There is no local error recovery: dependency or operation errors propagate. No expected warnings.

**Vectors:** tracked `01_the_status_table.out`: 63 rows (ST1–2), six December rows with both ordinary and overdue status (ST3), twelve chronological L2 rows from current through dpd_120_plus (ST4). No open adapter/path questions.
