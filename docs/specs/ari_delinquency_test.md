# ari_delinquency_test — wave 1

## Identity, entry and I/O
`examples/ari_delinquency_test.bas:86–93` loads [ARI](ari.md), ignores main args, reads `examples/fixtures/ari/delinquency.rpt` by line and joins with LF. ARI import later independently reads the same path; no state or files are written. Demonstrates positional extraction and ambiguous dates.

## Record layout and precision
The spec (34–84) drops three lines per formfeed and defines two date types: slash-delimited dmy and slash-delimited regex with replacement $3-$2-$1 as date. Repeated REGION sections extract region/region_code text. Their repeated BRANCH subsections optionally get an explicit date directive and capture integer branch_no, officer one line down, monetary branch_total two lines up, notes flushed right of a dotted leader, and remarks one to three lines down. Repeated loans tables stop on blanks or an indented rule. Collateral-indented rows continue the preceding logical row. Parallel columns: account 4–18, member 19–45, opened date 46–56, last money balance, and collateral right of label. Both helpers (19–31) render unknown as literal unknown and otherwise native strings; Money prints its cents.

## Business rules
| Rule | Source lines | Behavior |
|---|---|---|
| DEL-R01 | 34–84 | Assemble the spec with unchanged layout; append a date directive only when the supplied string is nonempty. |
| DEL-R02 | 92–126 | Parse with no date declaration, print ok/region count, then regions, branches, tables and parallel rows in source order. Each branch's table index restarts at zero. Trim account, member, officer, notes and remarks; collateral prints a trimmed value if known, otherwise a dash. |
| DEL-R03 | 128–143 | Print each diagnostic in returned order with reason, path and line. Inspect identical report/spec and print finding count/label; append arrow and hint only if hint is nonempty. |
| DEL-R04 | 145–154 | Import the file, printing ok and independent comparisons for physical lines, region count, diagnostic count, and first branch total. |
| DEL-R05 | 156–176 | Reparse with euro_date and count only ambiguous-date diagnostics (not missing collateral); print all account/date pairs. |
| DEL-R06 | 178–208 | Reparse with rewritten_date; walk the corresponding indexes in both outputs, compare displayed dates without early exit, and print agreement, first sample, date kind and money kind. |

## External calls and errors
Three `ari.parse`, one `ari.inspect` (which parses internally), and one `ari.import`. There is no example-level catch or fallback for a failed parse or a missing structural element. ARI's unknown fields and diagnostics are normal results.

## Test seeds
| Vector | Rules | Expected |
|---|---|---|
| DEL-V01 | DEL-R01–R06 | Tracked report; exact `examples/ari_delinquency_test.out`. Undeclared ambiguous dates unknown with diagnostics; absent collateral dash. Explicit dmy leaves zero ambiguous dates; transform agrees and yields date kind datetime. |
| DEL-V02 | DEL-R01 | Empty date directive contributes no line; nonempty contributes exactly one branch directive. |

## Risks
This example deliberately depends on exact ARI diagnostic and finding order and compares corresponding indexed rows, not merely the date set.
