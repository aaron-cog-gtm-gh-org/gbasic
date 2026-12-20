# JsonStrictTest — `examples/json_strict_test.bas`

## 1. Identity
| | |
|---|---|
| Source | 79 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.JsonStrictTest` over runtime `GbCodec` |
| Role | `json_encode` emits RFC 8259 JSON (`nothing` → `null`) beside the unchanged `encode` dialect; `json_encodable` is a side-effect-free preflight |
| Callers / callees | none / `json_encode`, `json_encodable`, `encode`, `decode`, `string`, `now`, `chr`; native `builtin_json_encode_value`, `json_encodable_value` |
| Golden | `examples/json_strict_test.out` (unchanged) |

## 2. Interface
`program main(args)` (:13); `args` unused. Function `helper(a)` (:77-79) exists only as a function value for :66.

## 3. Behaviour
| Lines | Case | Output |
|---|---|---|
| :15-23 | scalars: nothing, true, false, 0, 42, -17, 1.5, "", "plain" | `null true false 0 42 -17 1.5 "" "plain"` |
| :26-29 | escaping: `"` `\` kept escaped, `/` not; `\t` `\n`; chr(1), chr(31) as `\u0001` `\u001f`; non-ASCII (é, U+1F600) raw UTF-8 | golden lines 10-13 |
| :32-36 | containers `[]`, `{}`, arrays, ordered record | |
| :39-42 | `nothing` in every position → `null` | |
| :45-51 | representative body, key order kept | |
| :58-67 | `json_encodable`: record/nested ok true; unknown, `{a:unknown}`, `[unknown]`, nan, inf, a date (`now()`), a function false; nothing true | |
| :70-74 | dialect unchanged: `encode(nothing)` `nothing`, `encode(unknown)` `unknown`, `decode("[nothing,unknown]")[0]` `nothing`, `string([1, unknown, nothing])` `[1,unknown,nothing]` | |

## 4. gBASIC semantics
- Strings are UTF-8; `\u{...}` escapes are codepoints (Java uses surrogate pairs; output is the same UTF-8).
- `now()` is a date value; only its type matters (Java `run(Clock)`; output is clock-independent, tested).
- A function value is a value (`helper`), encodable by neither path.

## 5. Errors
`json_encode` raises on what `json_encodable` refuses: `unknown` (message names omitting the field or using nothing), NaN/infinity, other types. Not exercised by the program; covered in `GbCodecTest`.

## 6. Test vectors
| ID | Case | Expect |
|---|---|---|
| JST-V01 | program | golden |
| JST-R01 | fixed clock vs system clock | same stdout |

## 7. Risks
None known.
