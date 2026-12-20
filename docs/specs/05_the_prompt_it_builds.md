# 05_the_prompt_it_builds

## 1. Identity & role
`examples/nlq_cookbook/05_the_prompt_it_builds.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Render the prompt and catch an insufficient budget. Invoked directly; loads `nlq` at `examples/nlq_cookbook/05_the_prompt_it_builds.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example05ThePromptItBuilds`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `05_the_prompt_it_builds.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Token count and budget are rendered as integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/05_the_prompt_it_builds.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :4–19 | Always | Seed `trading.deal(deal_status, ctp_id, gross_vol_mmbtu)`, `trading.counterparty(ctp_id, name)`, `finance.gl_entry(amount)`; use vocab sample ACTIVE, SETTLED for deal status; ground `gross volume by counterparty for active deals` at limit 2. | Retains trading tables only. |
| R2 | :20–26 | Estimate at or below default budget | Request SQLite SQL. Print system, blank, user, blank and the estimated count/budget line. | Exact prompt in the golden; includes Tables and Column values sections and question, no formats or notes. `about 166 tokens, budget 3000`. |
| R3 | :31–36 | Estimate > 20 | Install resume-next trap, call the same prompt with budget 20; on error print blank and prefix the message with `refused: `. If there is no error skip both prints. | Prints the full golden refusal, mentioning 166 vs 20, the limit of 2, and that truncation drops schema, not the question. |

## 6. External calls & error propagation
`nlq.vocabulary` (`stdlib/nlq.bas:145`) and `ground` (`:894`) supply data to `prompt` (`:286–392`). Estimate is the ceiling of total prompt byte lengths divided by default 2.5 for this ASCII fixture. Budget refusal (`:375–380`) is captured at source lines 31–36 and does not reach stderr.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R3: original budget and forced 20, then normal exit. | Exact output in the sibling golden. |
| `V02` | R2–R3 boundary: run just the guarded call with the same fixture at 166, then at 165. | No output at 166; at 165, a blank line followed by the original refusal line with `against a budget of 165`. |

## 8. Open questions, dead code & risks
Lines 1 and 28–30 are comments. The false `if error` arm at the fixed budget of 20 is not reached by the entry point.
