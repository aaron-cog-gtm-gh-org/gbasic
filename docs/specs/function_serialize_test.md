# function_serialize_test

## 1. Identity & Role

- Source: [`examples/function_serialize_test.bas`](../../examples/function_serialize_test.bas); stdout oracle: [`examples/function_serialize_test.out`](../../examples/function_serialize_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.FunctionSerializeTest`.
- The CLI runs this same-program round-trip demonstration. It calls file-local `greet` and `describe` indirectly; its builtins are `serialize`, `deserialize`, `type`, `string`, and `print`. It loads no libraries.

## 2. Entry Contract

There is no explicit `program` block; top-level code runs without reading CLI arguments or stdin. File-local `greet(name)` returns `"hi " + name`; file-local `describe()` has no positional parameters and reads the method receiver's `name` and `balance` fields. There are no library exports or caller mutations. The normal run exits successfully with stdout `function\nhi bob\ntrue\nalice has 100\n` and no expected stderr.

## 3. Data, Records & Function Layouts

- `g` references the registered root function `greet`; `s` is its binary serialization held in a gBASIC string; `h` is the decoded callable.
- `account` is an ordered record with `name: "alice"` (string), `balance: 100` (exact integer), and `describe: describe` (unbound function value). `copy` is a decoded record with the same fields and order, not an alias of `account`.
- Wire subset used here (see `src/eval.c`'s `serialize_to_buffer` and `serialize_value`, and `include/serialize_tags.h`): header bytes `67 42 53 03` (ASCII `gBS`, version 3), then a tagged value. A blob is an unsigned LEB128 byte length followed by its bytes. Function tag `0e` is followed by a name blob, a library-present byte, and a library-name blob only if present; these two root functions have flag `00`. Record tag `07` is followed by a field count in unsigned LEB128 and ordered pairs of field-name blob and tagged value. String tag `05` precedes a blob; exact-integer number tag `04` precedes subtype `01` and an eight-byte signed little-endian integer. The native reader also accepts header versions 1 and 2; only v3 writes and readbacks are exercised by this source.

## 4. Precision, Semantics & Quirk Notes

Only function names and optional owning-library names travel, not executable code, pointer values, or a bound receiver. The destination registry must resolve a name before it becomes a usable function value. Equality compares registered name and owning library. The call `copy.describe()` binds `this` to `copy` at the call site; the bare function value stored in the record is not already bound. The exact integer `100` remains exact across the round trip and `string(100)` gives `"100"`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| FS-R01 | `examples/function_serialize_test.bas:5-7` | `greet` called with `name` | Prepend `"hi "` | Return the greeting |
| FS-R02 | `examples/function_serialize_test.bas:9-11` | Evaluate and round-trip bare `greet` | Store reference as `g`; serialize its root name to `s`; resolve name back to callable `h` | No stdout yet |
| FS-R03 | `examples/function_serialize_test.bas:12-14` | Inspect decoded `h` | Read type, call with `"bob"`, compare with `greet` | `function`, `hi bob`, `true` |
| FS-R04 | `examples/function_serialize_test.bas:17-19` | Invoke `describe` through a receiver field | Read `this.name` and `this.balance`; join name, `" has "`, and rendered balance | Return description; no record mutation |
| FS-R05 | `examples/function_serialize_test.bas:20-21` | Construct and round-trip `account` | Serialize ordered fields and their values; deserialize a fresh record and resolve the function field by name | `copy` holds all three fields |
| FS-R06 | `examples/function_serialize_test.bas:22-22` | Invoke `copy.describe()` | Bind decoded receiver as `this`, execute FS-R04, print the result | `alice has 100` |

## 6. External Calls & Error Propagation

No files, network calls, traps, or explicit error handling. A native `deserialize` argument that is not a string raises actor error 1003 (`deserialize: argument must be a string`); an invalid or undersized header raises 1003 (`deserialize: not a valid serialized value`). After a valid header, unknown registered names, truncated payloads, or trailing bytes raise 1003 (`deserialize: corrupt or truncated serialized data`). `serialize` refuses a function carrying a bound context (actor error 1003), rather than discarding that context. Calling `describe()` bare has no receiver and reading `this` raises an error. These are runtime refusal paths for the operations in the example, not additional branches taken by the fixed entry inputs.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| FS-V01 | FS-R01–R06 | Run original source | Success and all four golden lines, newline-terminated |
| FS-V02 | FS-R02, FS-R03 | Root registry contains `greet`; serialize its value then decode | Bytes `67 42 53 03 0e 05 67 72 65 65 74 00`; decoded callable compares equal to `greet` |
| FS-V03 | FS-R04–R06 | Decode the record; pass the same method value in a second record with `name: "eve", balance: 0` | Decoded original describes `alice has 100`; second receiver describes `eve has 0`; no mutation of either record |
| FS-V04 | FS-R02 | Decode FS-V02 bytes without `greet` in the receiving registry | Actor error 1003: `deserialize: corrupt or truncated serialized data`; no callable returned |
| FS-V05 | FS-R02, FS-R05 | Separately pass a non-string, an empty byte string, FS-V02 bytes without the final flag, and FS-V02 bytes with an extra trailing byte | Actor 1003 in each case: type error, header error, then payload error for each of the last two |
| FS-V06 | FS-R02, FS-R04 | Attempt to serialize a callable with a bound context; separately invoke `describe` bare | Serialization refuses the bound value; the bare method body fails on its `this` read |

## 8. Open Questions, Dead Code & Risks

Lines 1–3 and 16 are comments. No dead executable branch is present. The output oracle cannot prove byte-level format or error parity by itself; the bytes and refusal paths above are derived from the native codec, not from a Java implementation. This file does not exercise other serialization tags, persisted data, or cross-program calls.
