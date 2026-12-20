# 01_a_first_grounding

## 1. Identity & role
`examples/nlq_cookbook/01_a_first_grounding.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. First grounding: ranked schema evidence and the selection cut. Invoked directly; loads `nlq` at `examples/nlq_cookbook/01_a_first_grounding.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example01AFirstGrounding`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `01_a_first_grounding.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Counts and scores, when present, are exact integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/01_a_first_grounding.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :4–12 | Always | Set ordered tables `trading.deal`, `trading.counterparty`, `finance.gl_entry`, `warehouse.rpt_volume_gross`; attach columns respectively `deal_status,gross_vol_mmbtu`; `name`; `amount`; `total_volume`. | None. |
| R2 | :14,16–18 | Always | Ground `What is the gross volume by counterparty?` at limit 2; join terms, selected and near misses individually with comma + space. | `gross, volume, counterparty`; selected warehouse report then trading counterparty; near miss trading deal. |
| R3 | :19–22 | Always | Print a blank line, then search width, matched count, limit and cut; print another blank. | `searched 4 tables, 3 matched, kept 2, cut at score 3`. |
| R4 | :23–25 | For each detail, then stop when exhausted | Print two spaces, ID, two spaces + `score `, then the exact integer score. | `warehouse.rpt_volume_gross` scores 7, then `trading.counterparty` scores 3. |

## 6. External calls & error propagation
`nlq.ground` (`stdlib/nlq.bas:894`) returns selection and evidence; no trapped error.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R4: the literal catalog and question above | both detail rows print and the matched-but-not-kept table appears only in the near-miss line. |

## 8. Open questions, dead code & risks
Line 1 is comment-only.
