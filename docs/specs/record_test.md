# record_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/record_test.gb`](../../examples/record_test.gb). Minimal record construction, update, and dynamic lookup smoke test. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No arguments or stdin are read; no shared state or return value. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`customer`: ordered fields `name` text `Ada`, `age` exact integer `37`, `balance` exact decimal `120.00`. `field` is a string selector. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

The balance is a number literal, not a currency amount and not an integer; no arithmetic or rounding is performed.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/record_test.gb:1–7` | Construct record using equals separators | Store all authored values, then read and print name. | `Ada`. |
| R02 | `examples/record_test.gb:8–9` | Update name by dot | Replace name with `Grace` without changing the other fields. | `Grace`. |
| R03 | `examples/record_test.gb:11–12` | Look up by the value of `field` | Set selector to `age` and use its value as the string key. | `37`. |

## 6. External Calls & Error Propagation

Builtin print only; no trap, external program, or missing-key case.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R03 | Run supplied executable | `examples/record_test.out`. | `recordV01` |
| V02 | R01–R03 | Inspect initial and renamed record | Balance remains `GbNumber.Kind.DECIMAL` with exact value `120.00`; age lookup returns `37` in both. | `recordV02` |

## 8. Open Questions, Dead Code & Risks

The balance is intentionally unprinted; it must not be inferred absent from the golden.
