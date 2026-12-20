# has_builtin_test

## 1. Identity & role

Source: `examples/has_builtin_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.HasBuiltinTest`.
Standalone CLI regression example; no gBASIC callers. Explicit `program main(args)` (lines 5–44); ignores argument array. Probes source-build unqualified builtin membership, not Java library capabilities.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/has_builtin_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. Both parser and dispatch-only comparisons are exact, case-sensitive string matches (src/builtins.c:289–294,315–378). Dotted names raise rather than returning false (src/eval.c:41657–41695); no dotted argument is authored.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/has_builtin_test.bas:6–11` | Always | Print header and probe file_type, default, env, sha256, has_builtin | Five true lines |
| R02 | `examples/has_builtin_test.bas:17–23` | Each dispatch-only name, in listed order | Print MISSING: <name> iff probe false; print all present after the loop unconditionally | Header then all present on base build |
| R03 | `examples/has_builtin_test.bas:27–28` | Always | Probe retired bytes, lines, chars; join with spaces | Header then false false false |
| R04 | `examples/has_builtin_test.bas:30–36` | Always | Probe run, which, listen and definitely_not_a_builtin | Section headers and four false lines |
| R05 | `examples/has_builtin_test.bas:38–44` | file_type available / absent | Print section header then the matching capability message | new interpreter: precise checks available / released interpreter: fallback path |

## 6. Calls & error propagation

Calls `has_builtin`, `string` and `print`. Only probes names; no file, environment, cryptographic, or other probed functionality is invoked. Wrong type/arity or dotted names raise 1003 in the interpreter, outside the authored calls.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–05 | Source-base probe results | Exact same-stem transcript |
| V02 | 02,05 | Alternate probe without file_type, read, and folders | First answer false; MISSING: read then MISSING: folders; all present still printed; fallback message |
| V03 | 01,03,04 | Probe file_type / FILE_TYPE, bytes, listen | true / false, false, false |

## 8. Open questions, dead code & risks

The Java entry point supplies the snapshot only for this program's queried names; its internal injectable predicate represents other interpreter builds.
