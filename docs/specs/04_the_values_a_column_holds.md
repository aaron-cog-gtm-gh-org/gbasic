# 04_the_values_a_column_holds

## 1. Identity & role
`examples/nlq_cookbook/04_the_values_a_column_holds.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Report complete vocabularies, an exemplar and a case mismatch. Invoked directly; loads `nlq` at `examples/nlq_cookbook/04_the_values_a_column_holds.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example04TheValuesAColumnHolds`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `04_the_values_a_column_holds.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Sample rows add a `values` string array. Identifiers join components with periods; the vocabulary maps an identifier to an ordered string array, and exemplars map it to a string.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Counts and scores, when present, are exact integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/04_the_values_a_column_holds.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :4–17 | Caps of five, each returned key | Seed `trading.deal` with `deal_status` = ACTIVE, SETTLED, CANCELLED and `deal_ref` = D-0001, D-0002, D-0000000917. Iterate vocabulary keys in insertion order; print qualified key and joined original samples. | Status line first, reference line second, all samples retained. |
| R2 | :23–25 | Cap of two | Rebuild vocabulary; both distinct counts (3) exceed 2, so both whole columns are omitted. | Blank then `capped at 2 -- columns with a vocabulary: 0`. |
| R3 | :27–28 | Distinct minimum of two | Select the longest sample in an eligible column; display the reference by fully qualified key. | `deal_ref looks like: D-0000000917`. |
| R4 | :31–36 | Each literal mismatch (none means no output) | Ground `how many deals are active?`; compare the resulting table's vocabulary to question terms. | Blank, `said 'active' but trading.deal.deal_status stores 'ACTIVE'`, and `why: the question's wording differs in case from the stored value`. |

## 6. External calls & error propagation
`nlq.vocabulary` (`stdlib/nlq.bas:145–183`) omits overflow entirely; `exemplars` (`:193–226`) keeps the first longest sample; `ground` (`:894`) and `check_literals` (`:231–255`) restrict diagnostics to selected tables. No error traps.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R4: both three-value groups run with cap 5 and cap 2 | the exemplar and the sole mismatch are emitted in the final two stages. |

## 8. Open questions, dead code & risks
Lines 1, 8, 19–22 and 30 are comments.
