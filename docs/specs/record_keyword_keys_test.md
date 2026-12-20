# record_keyword_keys_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/record_keyword_keys_test.bas`](../../examples/record_keyword_keys_test.bas). Regression for reserved-word record keys and coexistence with keyword control flow. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

`program main(args)` receives a zero-based string array (line 19); never reads or mutates it. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`r` has `from:"src", to:"dst", next:1, end:2, error:"none", for:3, if:4, in:5, not:6, print:7, while:8, function:9, as:"money"`. `q` starts empty, then contains exact integer 5 under `Rate (%)`. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Key spelling is literal and case-sensitive. Bracket expressions are string-key access, not positional access. The comments explicitly exclude testing dot access for reserved words.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/record_keyword_keys_test.bas:19–36` | Construct `r`, then read the ten requested names | Keep all thirteen declared keys; concatenate each requested value with the source's exact padded label. | First ten lines of the golden; `in`, `while`, `function` are stored but not printed. |
| R02 | `examples/record_keyword_keys_test.bas:38–44` | `i < 2` / otherwise | Initialize `i=0`; add 1 each iteration while below 2, then fall through. | `keywords still parse as keywords: i = 2`. |
| R03 | `examples/record_keyword_keys_test.bas:46–51` | Assign a dynamic non-identifier key to empty `q` | Insert `Rate (%)` with value 5, then read by the same key. | `non-identifier key = 5`. |

## 6. External Calls & Error Propagation

Only builtin printing; no error trapping or external program calls.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R03 | Run main with unused arguments | `examples/record_keyword_keys_test.out`. | `recordKeywordKeysV01` |
| V02 | R01, R03 | Inspect `r` and `q` before rendering | Stored but unprinted keys `in`, `while`, `function` are 5, 8, 9; `Rate (%)` is exactly 5 and lowercase lookup does not match. | `recordKeywordKeysV02` |

## 8. Open Questions, Dead Code & Risks

Historical parser commentary at lines 1–17 and 33–35 is explanation only, not additional runtime behavior.
