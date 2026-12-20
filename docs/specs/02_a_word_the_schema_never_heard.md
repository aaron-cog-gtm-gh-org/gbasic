# 02_a_word_the_schema_never_heard

## 1. Identity & role
`examples/nlq_cookbook/02_a_word_the_schema_never_heard.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Contrast default grounding with a domain synonym. Invoked directly; loads `nlq` at `examples/nlq_cookbook/02_a_word_the_schema_never_heard.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example02AWordTheSchemaNeverHeard`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `02_a_word_the_schema_never_heard.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Counts and scores, when present, are exact integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/02_a_word_the_schema_never_heard.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :4–11 | Always | Tables in order: `warehouse.rpt_volume_gross(total_volume, ctp_code)`, `trading.ctp(code, name)`; question `gross volume by counterparty`. | None. |
| R2 | :13–15 | Default options | Ground, join unresolved and tables separately. | `unresolved: counterparty`, `selected:   warehouse.rpt_volume_gross`. |
| R3 | :18,20–24 | Explicit synonym | Ground same input with `counterparty: ["ctp"]`; print blank, heading, unresolved count, joined selected tables. | `with the synonym declared --`, `unresolved: 0`, `selected:   warehouse.rpt_volume_gross, trading.ctp`. |

## 6. External calls & error propagation
`nlq.ground` (`stdlib/nlq.bas:894`) takes the options record on both calls; no trapped error.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R3: invoke both option cases with the same catalog | assert the unresolved word disappears and the second table appears only with the synonym. |

## 8. Open questions, dead code & risks
Lines 1 and 17 are comments.
