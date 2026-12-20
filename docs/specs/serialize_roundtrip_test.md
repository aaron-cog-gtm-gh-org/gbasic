# serialize_roundtrip_test

## Identity & role
Wave 0 standalone example, [source](../../examples/serialize_roundtrip_test.bas), [stdout oracle](../../examples/serialize_roundtrip_test.out).
No gBASIC callers or loaded modules in this program. Binary-safe value serialization (also used by ArrayCowTest); no local functions.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output. Serialized packets are binary strings, start with `gBS` and version byte 3, and use tagged values, little-endian fixed-width fields and unsigned LEB128 lengths (`src/eval.c:20538–20572`, `src/eval.c:20714–20841`). This batch uses only the demonstrated v3 value kinds.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [2–6](../../examples/serialize_roundtrip_test.bas#L2) | Scalar tags | Encode and decode exact `42`, `hello`, `true`, `nothing`, `unknown`; compare the first four and use the unknown predicate on the last; print true five times. |
| R02 | [9–11](../../examples/serialize_roundtrip_test.bas#L9) | Embedded zero byte | Form `a` + NUL + `b`; round trip compares equal and byte count is `3`. |
| R03 | [14–15](../../examples/serialize_roundtrip_test.bas#L14) | Array payload | Decode `[10,20,30]`, exact sum at indices 0–2 prints `60`. |
| R04 | [16–18](../../examples/serialize_roundtrip_test.bas#L16) | Record payload | Decode ordered `name=Ada, age=36`; print `Ada`, `36`. |
| R05 | [19–21](../../examples/serialize_roundtrip_test.bas#L19) | Nested containers | Decode record containing tags array and inner record; print tags[1] `y`, inner.k `7`. |
| R06 | [24–27](../../examples/serialize_roundtrip_test.bas#L24) | Typed date and money | Apply date modifier with day precision and USD modifier to exact `19.95`; reconstructed values compare equal; print true twice. |
| R07 | [30](../../examples/serialize_roundtrip_test.bas#L30) | Binary string type | Serialized `{a:1}` is itself a binary-safe string; print true. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R01–R07 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
