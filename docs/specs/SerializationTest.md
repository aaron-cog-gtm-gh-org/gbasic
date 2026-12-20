# SerializationTest — `examples/serialization_test.bas`

## 1. Identity
| | |
|---|---|
| Source | 45 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.SerializationTest` over runtime `GbCodec` |
| Role | `encode`/`decode` of primitives and of nested records with arrays, multiline and escaped strings |
| Callers / callees | none / `encode`, `decode`, `print`, `len` |
| Golden | `examples/serialization_test.out` (unchanged) |

## 2. Interface
Top-level script; no arguments, no files. Globals `primitive`, `original`, `copy`, `project`, `loaded`.

## 3. Behaviour
| Lines | Case | Output |
|---|---|---|
| :1-7 | encode 42, an escaped string, true, false, nothing, unknown, "" | `42`, `"quote: \"yes\" \\ ok"`, `true`, `false`, `nothing`, `unknown`, `""` |
| :9-15 | decode a mixed array; `print` each element | `1 two true false nothing unknown` (strings print raw) |
| :17-31 | round-trip a record with a nested record, an array and a two-line string | `Cellar 2 0 lamp note`, then the two description lines with raw quotes and backslash |
| :33-45 | round-trip a project with arrays of records and an empty array | `The Lantern Room Hall 2 cellar 0` |

## 4. gBASIC semantics
- Record literals are ordered; field access `copy.exits.north`; arrays zero-based (`items[0]`).
- `decode(encode(x))` is a deep copy — no aliasing with `original`.
- `print(string)` prints raw text; `print(number)` the display form.
- `len(array)` counts elements (`0`).
- The string literal at :21-22 spans a line: it holds an LF.

## 5. Errors
None on this input.

## 6. Test vectors
| ID | Case | Expect |
|---|---|---|
| ST-V01 | program | golden |

## 7. Risks
None known.
