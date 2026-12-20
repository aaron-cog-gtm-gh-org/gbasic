# EncodeRoundtripTest — `examples/encode_roundtrip_test.bas`

## 1. Identity
| | |
|---|---|
| Source | 68 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.EncodeRoundtripTest` over runtime `GbCodec` |
| Role | The `encode` dialect round-trips `inf`, `-inf`, `nan`, `-nan`; `json_encodable` still refuses them |
| Callers / callees | none / `number`, `encode`, `decode`, `string`, `json_encodable`; native `encode_value_to_builder`, `builtin_decode_text`, `json_encodable_value` (src/eval.c) |
| Golden | `examples/encode_roundtrip_test.out` (byte-exact, unchanged) |

## 2. Interface
Top-level script; no arguments, no files. Globals `inf`, `ninf`, `nan` (:18-20), `overflow = number("1e308") * 10` (:21, inexact overflow to `inf`, no warning — inexact operands), `back`, `deep`, `negnan`.

## 3. Behaviour
| Lines | Action | Output |
|---|---|---|
| :24-27 | `encode({a = x})` for inf, -inf, nan, overflow | `{"a":inf}`, `{"a":-inf}`, `{"a":nan}`, `{"a":inf}` |
| :30-33 | decode back, `string` each | `inf`, `-inf`, `nan` |
| :36-47 | nested array beside `nothing`, `unknown`, `0.1` | `inf -inf nan nothing unknown 0.1` |
| :53-55 | `-nan` encodes and decodes as `-nan` | `{"a":-nan}`, `-nan` |
| :61-63 | `decode(encode(v)) = v` for ±inf; NaN compared through `string` (NaN ≠ NaN) | `true` ×3 |
| :66-68 | `json_encodable(inf)`, `(nan)`, `({a=1,b="two"})` | `false false true` |

## 4. gBASIC semantics
- `{a = x}` is an ordered record literal; key order is preserved by `encode`.
- `0.1` is an exact decimal and renders `0.1`.
- `nothing` and `unknown` are distinct and each keeps its own spelling in the dialect.
- Number text in `encode` is the display formatter (`GbPrint.format`); non-finite values are bare words, which RFC 8259 forbids — hence the strict path refusing them.

## 5. Errors
None on this input. `encode` refuses dates, functions, files and other live values with `encode supports numbers, strings, booleans, nothing, unknown, arrays, and records`.

## 6. Test vectors
| ID | Case | Expect |
|---|---|---|
| ERT-V01 | program | golden `examples/encode_roundtrip_test.out` |
| Codec | `GbCodecTest` (escaping, number text, every decode error at its byte, strict reader refusals) | each expected string observed from `./gbasic` |

## 7. Risks
- `decode` builds exact numbers through `GbNumber.parse`; the native reader's exact/inexact choice for exponent forms (`1.0e0` inexact, `12.50` exact) was checked only on the cases in `GbCodecTest`.
