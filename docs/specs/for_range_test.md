# for_range_test — deep spec

## 1. Identity & Role
- Source: `examples/for_range_test.bas` (99 lines; :1-14 comments), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — counted `for i = a to b [step c] ... end for`.
- Callers: none. Callees: `print`. Java target: `org.gbasic.migration.examples.ForRangeTest`. Oracle: `examples/for_range_test.out` (11 lines).

## 2. Entry Contract
`program main(args)` (:16-99); `args` unused. No stdin/env. Exit 0; stderr empty.

## 3. Files, Keys & Record Layouts
None.

## 4. Precision, Date & Quirk Notes
- `to` is INCLUSIVE; bounds and step are evaluated ONCE at entry (:49-57).
- Positive step continues while counter ≤ limit; negative step while counter ≥ limit. `for i = 5 to 1` (default step 1) runs zero times (:43-47).
- The counter is an ordinary variable and afterwards holds the last value the body saw, not the stepped-past value (:61-63 → 3). (Observed with the interpreter: when the loop runs zero times the counter is not assigned and keeps its prior value.)
- Exact decimal counter (:36): `0 + 0.25` stays an exact decimal; display strips trailing zeros (`1.00` → `1`, `0.50` → `0.5`). Java: `GbNumber.parse("0.25")`, `calculate(ADD)`, `compare`.
- String `+` number appends display text; every line ends with a trailing space before LF where the source appends `" "`.
- Warning 2112 (exact overflow) is unreachable: all values are tiny literals. Java passes a sink that throws if it is ever invoked rather than dropping it.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| FORRANGE-R01 | :17-21 | 1 to 5 | inclusive | `ascending      : 1 2 3 4 5 ` |
| FORRANGE-R02 | :23-27 | 0 to 10 step 2 | | `step 2         : 0 2 4 6 8 10 ` |
| FORRANGE-R03 | :29-33 | 5 to 1 step -1 | counts down | `step -1        : 5 4 3 2 1 ` |
| FORRANGE-R04 | :35-39 | 0 to 1 step 0.25 | exact decimal steps | `fractional step: 0 0.25 0.5 0.75 1 ` |
| FORRANGE-R05 | :43-47 | 5 to 1, step 1 | zero passes | `5 to 1 ran     : no` |
| FORRANGE-R06 | :51-57 | 1 to limit (3), body sets limit = 99 | limit captured at entry | `limit fixed    : 1 2 3 ` |
| FORRANGE-R07 | :61-63 | empty body 1 to 3 | counter = 3 after | `counter after  : 3` |
| FORRANGE-R08 | :65-75 | 1 to 10; i = 3 `continue`; i > 5 `break` | | `break/continue : 1 2 4 5 ` |
| FORRANGE-R09 | :77-83 | nested 1..3 × 1..i | total = 6 | `nested total   : 6` |
| FORRANGE-R10 | :86-91 | n = 2; n-1 to n*2 | 1..4 | `expr bounds    : 1 2 3 4 ` |
| FORRANGE-R11 | :94-98 | for each over [10,20,30] | | `for each       : 10 20 30 ` |

## 6. External Calls & Error Propagation
None; no runtime error reachable.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R11 | program | bytes of `examples/for_range_test.out` |
| V01 | R01-R03 | (1,5,1), (0,10,2), (0,10,3), (5,1,-1), (1,5,-1) | `1 2 3 4 5 `, `0 2 4 6 8 10 `, `0 3 6 9 `, `5 4 3 2 1 `, `` |
| V02 | R04 | fractional | `0 0.25 0.5 0.75 1 ` |
| V03 | R05 | (5,1), (1,1) | `no`, `yes` |
| V04 | R06-R07 | limit 3; 1 to 3 | `1 2 3 `; 3 |
| V05 | R08-R11 | as program; nested(0) | `1 2 4 5 `, 6, 0, `1 2 3 4 `, `10 20 30 ` |

## 8. Open Questions, Dead Code & Risks
- No dead code. Counter-mutation semantics (the body assigning the counter) are not exercised here; they are covered by `gosub_and_for_counter_test`.
