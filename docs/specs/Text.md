# Text

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); library `text` in `examples/libs/text.bas:1-5`; Java target `org.gbasic.migration.examples.libs.Text`. The inventory lists no caller for this physical file (`.migration/call_graph.json`, key `examples/libs/text.bas`). In particular, `examples/load_test.bas:7-15` defines and loads its own same-named library. The only callee here is builtin `upper` (`examples/libs/text.bas:3`).

## 2. Entry Contract

`shout` is an exported assignment modifier, not an ordinary function or a compare modifier (`examples/libs/text.bas:2-4`). The incoming right-hand assignment value is available as implicit read-only `value`; there are no explicit parameters. For text input the body returns transformed text for the caller's assignment; the body does not write the destination itself. No main, globals, or independent process return code.

## 3. Files, Keys & Record Layouts

None. The library has no file access, record storage, stdout, or other side effects of its own (`examples/libs/text.bas:1-5`).

## 4. Precision, Date & Quirk Notes

No numeric or date calculations. `upper(value)` uses full locale-independent Unicode uppercase mappings, not title case, case folding, or ASCII-only uppercasing (`src/eval.c:2698-2706`; `docs/reference.md:1403-1411`). One code point can expand into several; the interpreter uses Unicode 16.0.0 and copies malformed UTF-8 bytes unchanged (`src/unicode_case.h:1-5`; `src/eval.c:2698-2706`). No trimming, normalization, or numeric coercion occurs.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| TX-R01 | `examples/libs/text.bas:1-5` | Library made visible via a caller's import | Register exported modifier for assignment only; do not execute body | `shout` available in the importing scope; no stdout |
| TX-R02 | `examples/libs/text.bas:2-4` | Assignment invokes `shout` with a string | Return `upper(value)` for destination storage | Uppercase string; empty stays empty, embedded NUL remains |
| TX-R03 | `examples/libs/text.bas:3` | Assignment invokes `shout` with a nonstring | `upper` rejects the input instead of coercing or returning a replacement | Error 1003, `upper expects a string`; no transformed result |

## 6. External Calls & Error Propagation

`upper(value)` delegates to `builtin_upper_value` (`src/eval.c:18646-18658`); the modifier does not catch that error. An importer may use the exported modifier in its assignment scope; unqualified modifier resolution prefers locals, then loaded libraries, then builtins (`docs/reference.md:2174-2193`). This file does not load anything.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| TX-V01 | TX-R01, TX-R02 | Load this physical file; assign `"hello"` through `shout` | Destination becomes `"HELLO"`; no stdout from the library |
| TX-V02 | TX-R02 | Assign `""` and `"straße café"` through `shout` | `""` and `"STRASSE CAFÉ"` |
| TX-V03 | TX-R02 | Assign text with bytes `61 00 62` (hex) | Text bytes `41 00 42` (hex) |
| TX-V04 | TX-R03 | Apply the modifier to exact integer `42` | Error 1003, `upper expects a string` |

## 8. Open Questions, Dead Code & Risks

All five lines are mapped; no dead code or sibling golden. Direct caller fixtures must import this file rather than borrowing the same-file declaration in `examples/load_test.bas`. Java 17's casing tables and a Java `String` input alone do not establish Unicode-16 or malformed-byte parity.
