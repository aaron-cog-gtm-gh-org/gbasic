# conversion_builtin_test

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/conversion_builtin_test.bas`](../../examples/conversion_builtin_test.bas).
Conversion and unified display of scalar and compound values. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

Number parsing retains exact integral/decimal kinds; compound conversions decode text or pass through an existing value. The renderer preserves record insertion order and quotes nested strings. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/conversion_builtin_test.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 1–3 | Always | Convert integer string, decimal string and existing number. | `55`, `55.5`, `42`. |
| R02 | 4–7 | Always | Convert exact lowercase true/false strings, then pass each Boolean through unchanged. | `true`, `false`, `true`, `false`. |
| R03 | 8–9 | Always | Decode array text; pass through existing string array. | `[1,2,3]`, `["a","b"]`. |
| R04 | 10–11 | Always | Decode ordered record text; pass through ordered literal record. | `{"x":1,"y":2}`, `{"name":"test","value":42}`. |

## 6. Calls & error propagation

Number, Boolean, array, record and print builtins only. In `src/eval.c:43305–43467`, unsupported value types raise rather than producing default values, and failed decode propagates before the shape check.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R04 | Original program with no args | Byte-exact [stdout](../../examples/conversion_builtin_test.out), unchanged. |
| V02 | R01–R04 | Integer above 2^53; `TRUE`; decoded scalar for array; decoded array for record; malformed array | Exact integer; invalid Boolean text; wrong container kinds rejected; malformed text propagates a decode error. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
