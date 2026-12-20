# 03_when_it_refuses

## 1. Identity & role
`examples/nlq_cookbook/03_when_it_refuses.bas`, wave 1 batch `wave-1-07-nlq-cookbook`. Refusable numeric staging partitions versus distinguishable regional partitions. Invoked directly; loads `nlq` at `examples/nlq_cookbook/03_when_it_refuses.bas:2`. Java: `org.gbasic.migration.examples.nlq_cookbook.Example03WhenItRefuses`.

## 2. Entry contract
Top-level script with hard-coded inputs. No arguments read, stdin, process environment or global store. UTF-8 stdout with LF; expected full stdout is the unchanged sibling `03_when_it_refuses.out`. Expected stderr is empty, exit status 0.

## 3. Files, keys & record layouts
No database, files, network, locks or external model. Catalog records contain ordered `tables` rows (`schema`, `table` strings) and ordered `columns` rows (same fields plus `column` string). Identifiers join components with periods; records and arrays are in memory.

## 4. Precision, date & quirk notes
No money, date handling or explicit rounding. Labels and their spaces, array ordering, LF blank lines and lowercase boolean rendering are observable. Counts and scores, when present, are exact integers.

## 5. Exhaustive business rules & branches
Line references prefixed with `:` are relative to `examples/nlq_cookbook/03_when_it_refuses.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R1 | :6–14 | First fixture | Build `staging`, `staging_2`, `staging_3`, each with `deal_load(deal_id)`; call plan with empty vocab/options and `how many rows are in the deal load?`. | `ok: false`. |
| R2 | :15–18 | Each refusal; skip body if empty | Print kind and joined candidates, then reason. | One `same_name_different_schema` in fixture order; reason: `these schemas differ only by a number, so the catalog does not say which is live; ranking one would be a guess`. |
| R3 | :23–33 | Second fixture | Build `trading`, `trading_emea`, `trading_apac` each with `deal(deal_id)`; plan `how many deals are there?` with empty vocab/options. Print blank, regional result, joined tables. | `regional partitions -- ok: true`; `tables: trading.deal, trading_apac.deal, trading_emea.deal`. |

## 6. External calls & error propagation
`nlq.plan` (`stdlib/nlq.bas:515–575`) returns the ambiguity as data before building a prompt; region suffixes are distinguishable. Neither call throws for these fixtures.

## 7. Test-vector seed table

| Vector | Rules / input | Expected output and mutations |
|---|---|---|
| `V01` | R1–R3: staged and regional catalogs above | refusal candidates include all three staged schemas, only the second plan is OK. |

## 8. Open questions, dead code & risks
Lines 1, 4–5 and 20–22 are comments.
