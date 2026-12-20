# 06_reading_the_answer_back

## 1. Identity & role
`examples/nlq_cookbook/06_reading_the_answer_back.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Plan a query, inspect model text, and return an exact answer with provenance. Invoked directly; loads `nlq` at `examples/nlq_cookbook/06_reading_the_answer_back.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example06ReadingTheAnswerBack`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `06_reading_the_answer_back.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. The answer is an exact decimal parsed directly from text.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/06_reading_the_answer_back.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :4–12 | Always | Seed `trading.deal(deal_status, gross_vol_mmbtu)` and `archive.deal_2015(gross_vol_mmbtu)`; plan `total gross volume of active deals` with empty vocab, limit 1, dialect SQLite SQL. | `planned: trading.deal`. |
| R2 | :16–21 | Fenced valid SELECT | Build a SQL fence with literal LF. Interpret and print OK and the trimmed, unfenced SQL. | `ok:  true`; selects sum of gross volume from `trading.deal` with `deal_status = 'ACTIVE'`. |
| R3 | :25–30 | Off-plan SELECT | Interpret the archive SELECT, print blank and status, then one line per problem. | `off-plan -- ok: false`; one `ungrounded_table (archive.deal_2015)`, reason in golden. |
| R4 | :34–39 | DELETE instead of query | Interpret the DELETE over the selected table; same loop and line format. | `a write -- ok: false`; `not_read_only (delete)` then `not_a_query ()`, reasons in golden. |
| R5 | :43–47 | Accepted reading and one pre-supplied row | Settle `[{total: 41250.5}]`; print blank, exact rendered value, column, count, question and accepted SQL. | `answer: 41250.5 (total), from 1 row`, then original question and SQL. |

## 6. External calls & error propagation
`nlq.plan` (`stdlib/nlq.bas:515`), `interpret` (`:666–693`) and `settle` (`:698–713`). The invalid readings return problem records from `check_sql` (`:413–447`); they are never sent to a database or passed to `settle`.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R5: original model-text cases and exact single row. | Exact output in the sibling golden. |
| `V02` | R2/R5: accepted trading SELECT with zero result rows. | `unknown`, empty column, count 0, and the same SQL, table, question, and key `bd7806f7`. |

## 8. Open questions, dead code & risks
Lines 1, 14–15, 23–24, 32–33 and 41–42 are comments. The literal `41250.5` is an exact decimal, not a binary float.
