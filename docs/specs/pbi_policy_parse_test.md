# pbi_policy_parse_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/pbi_policy_parse_test.bas`](../../examples/pbi_policy_parse_test.bas). Shows that PBI annotations do not replace literal field values before derivation. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No args, stdin, globals shared with another program, or return value. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

One ordered `account` record: owner copy/string, bank link/string, balance reset/integer, score reset/integer, scratch exclude/string, plain implicit copy/integer. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Reset expressions `0` and `3 + 4` are deferred, not used on construction. `exclude` does not omit a field from the prototype. No dates or rounding.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/pbi_policy_parse_test.bas:4–11` | Construct literal (no `new`) | Keep `owner="Ada"`, `bank="First Bank"`, `balance=100`, `score=99`, `scratch="temp"`, `plain=42`. | All six fields exist in source order. |
| R02 | `examples/pbi_policy_parse_test.bas:13–18` | Read each field by name | Print the colon value, not a policy value. | `Ada`, `First Bank`, `100`, `99`, `temp`, `42` on separate lines. |
| R03 | `examples/pbi_policy_parse_test.bas:19` | Enumerate then count | Count all own keys, including excluded-on-derive `scratch`. | `6`. |

## 6. External Calls & Error Propagation

Only builtin `print`, `keys` and `count`; no calls to another program and no error trap.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R03 | Run literal with its supplied values | `examples/pbi_policy_parse_test.out`. | `pbiPolicyParseV01` |
| V02 | R01, R03 | Inspect fresh account before derivation | Keys stay in literal order, balance and score are 100 and 99, and scratch is still `temp`. | `pbiPolicyParseV02` |

## 8. Open Questions, Dead Code & Risks

Lines 1–3 are phase-history comments; they do not imply that the current interpreter lacks `new`. This program never derives the account.
