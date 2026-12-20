# crypto_json_hostile_test

## 1. Identity & Role

`examples/crypto_json_hostile_test.bas` · Wave 1 · CLI rejection/acceptance regression for the current strict parser exposed by `stdlib/crypto.bas` (17).

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

No files; exact parser cases are inline.

## 4. Precision, Date & Quirk Notes

Valid plain fractional literal -1.5 is exact; exponent forms express inexact numbers under gBASIC. A parsed JSON null maps to unknown in this library, distinct from an absent entire decode result.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/crypto_json_hostile_test.bas:20–39` | For each of 32 inputs (21–27) | Call json_decode; only accepted results increment escaped and print the rejected-by-contract input and stringified record; always print total and escaped counts. | Current parser prints 32 cases and zero escaped; no ESCAPED lines. |
| R02 | `examples/crypto_json_hostile_test.bas:44–45` | Syntactically numeric but outside finite magnitude | Decode positive and negative exponent overflow examples and test for unknown. | Both true, with distinct prefixes. |
| R03 | `examples/crypto_json_hostile_test.bas:48–57` | Valid flat object | Decode and print zero, -1.5, 2e3, -0.5E-2, 1234567890, string t, true, false, and is_unknown(null). | 0, -1.5, 2000, -0.005, 1234567890, t, true, false, true. |

## 6. External Calls & Error Propagation

All decoding uses Crypto.jsonDecode. The driver does not catch a raised decode error.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | For each of 32 inputs (21–27); literals in rule | Current parser prints 32 cases and zero escaped; no ESCAPED lines. |
| V02 | R02 | Syntactically numeric but outside finite magnitude; literals in rule | Both true, with distinct prefixes. |
| V03 | R03 | Valid flat object; literals in rule | 0, -1.5, 2000, -0.005, 1234567890, t, true, false, true. |

## 8. Open Questions, Dead Code & Risks

Lines 1–15 describe prior code, not a mode of this program; `examples/crypto_json_hostile_test.out` is the exact current output.
