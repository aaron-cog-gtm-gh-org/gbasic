# record_string_keys_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/record_string_keys_test.bas`](../../examples/record_string_keys_test.bas). Regression for quoted record keys, duplicate lookup, text serialization, and generic record helpers. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No inputs, stdin, shared session state or return value. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`h` stores `content-type` (text), `x y`, `plain`, `on` (integers). `r` and `r2` store `plain`; `e`, `q` and `u` hold one integer/boolean under `a-b`, `say "hi"` and `prix en €` respectively. `enc` is gBASIC encode text, `back` is decoded data, `h2` is a filtered record. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Quoted and bare names share the same lookup namespace. Duplicate declarations remain ordered and lookup observes the first for the literal at line 17. `encode` here emits a compact JSON-compatible subset of gBASIC text, not the binary `serialize` format.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/record_string_keys_test.bas:7–12` | Construct mixed-name `h` and read fields | Use exact dynamic keys for punctuation, space and keyword; ordinary dot name for `plain`. | `text/html`, `5`, `1`, `2`. |
| R02 | `examples/record_string_keys_test.bas:14–18` | Read a quoted identifier / read a duplicate | A quoted `plain` is accessible by dot; the first `plain` declaration in `r2` wins lookup. | `10`, `1` (not `2`). |
| R03 | `examples/record_string_keys_test.bas:20–30` | Build with `=`, escaped quotes, and Unicode | Store exact decoded key text; the equals separator and colon are interchangeable here. | `7`, `true`, `9`. |
| R04 | `examples/record_string_keys_test.bas:32–36` | Encode then decode `h` | Encode `{"content-type":"text/html","x y":5,"plain":1,"on":2}`, parse and look up the first two fields by the original keys. | `text/html`, `5`. |
| R05 | `examples/record_string_keys_test.bas:38–42` | Check membership, count, and remove quoted key | `content-type` is present; all four keys count; remove `x y` from a new record. | `true`, `4`, `false`. |

## 6. External Calls & Error Propagation

Builtin print, encode/decode, has/count/keys/remove_key only; valid in-memory flat record input, no trap or external program calls.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R05 | Run supplied literal suite | `examples/record_string_keys_test.out`. | `recordStringKeysV01` |
| V02 | R02, R05 | Use two `plain` fields, then remove `plain` | Lookup returns first value 1, enumeration retains both entries, removal erases both and does not mutate the original. | `recordStringKeysV02` |
| V03 | R03–R04 | Round-trip a flat record with an escaped quote and `€` in keys | Encoded keys escape the embedded quotes; decoded keys match exact spelling and preserve values. | `recordStringKeysV03` |

## 8. Open Questions, Dead Code & Risks

A complete general-purpose gBASIC decode implementation is outside this example; the observed encode/decode values are flat records of text and exact integers.
