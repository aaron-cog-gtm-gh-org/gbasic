# 07_the_cache_key

## 1. Identity & role
`examples/nlq_cookbook/07_the_cache_key.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Observe cache-key stability and changes without storing a cache. Invoked directly; loads `nlq` at `examples/nlq_cookbook/07_the_cache_key.bas:3`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example07TheCacheKey`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `07_the_cache_key.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Counts and scores, when present, are exact integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/07_the_cache_key.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :5–11 | Always | Plan `total gross volume of active deals` with empty vocab/options and `trading.deal(deal_status, gross_vol_mmbtu)`; take key. | `key: bd7806f7`. |
| R2 | :14 | Same inputs | Re-plan and compare the key to base. | `same question again:        true`. |
| R3 | :19–22 | Add unrelated table | Copy catalog by value, append `finance.gl_entry(amount)` to the copy only, re-plan, compare. | `an unrelated table arrives: true`. |
| R4 | :27–29 | Remove selected column | Use original tables and only the `deal_status` column; re-plan, compare. | `its own column is dropped:  false`. |
| R5 | :32–33 | Add synonym | Use original catalog and explicit `volume: ["mmbtu"]`; re-plan, compare. | `a synonym is declared:      false`. |

## 6. External calls & error propagation
`nlq.plan` (`stdlib/nlq.bas:515`) delegates the key to `_plan_key` (`:591–612`): normalized question terms, sorted selected table IDs and column names, selected vocab and declared synonyms; its display is eight lowercase hex digits. No errors trapped.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R5: the four comparisons are true, true, false, false and the base key is exactly as above. | Exact output in the sibling golden. |
| `V02` | R3: import the unrelated table into a copy of the original catalog. | Original still contains one table and two columns, in the original order. Copy appends `finance.gl_entry(amount)`. |

## 8. Open questions, dead code & risks
Lines 1–2, 13, 16–18, 24–26 and 31 are comments. This is an opaque cache identifier, not a security credential.
