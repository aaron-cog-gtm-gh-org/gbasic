# pbi_constructor_depth_test

## 1. Identity & role

Source: `examples/pbi_constructor_depth_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.PbiConstructorDepthTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments. Local functions `next_serial()`, `build_engine()`, `assemble_car()`, `field_or(rec,name,fallback)`, and `check(label,got,want)`. Constructors mutate their implicit `this` and captured global counters; field_or and check read supplied values.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/pbi_constructor_depth_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. COPY recurses on deriving records; LINK shares its cell. RESET re-evaluates in field order, at every level; constructor runs only for explicit new (src/eval.c:49950–50000,50094–50157).

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/pbi_constructor_depth_test.bas:30–47` | Empty trackers; call corresponding helper | Append s/b/a and count; serial returns count; constructors set this.built / this.assembled | Exact counts |
| R02 | `examples/pbi_constructor_depth_test.bas:54–59` | has(rec,name) true / false | Return bracket value if present, otherwise fallback | Caller-supplied fallback for absent field only |
| R03 | `examples/pbi_constructor_depth_test.bas:61–67` | got = want / otherwise | Format self-check | ok with three spaces, or MISMATCH <label>: got <got>, want <want> |
| R04 | `examples/pbi_constructor_depth_test.bas:69–84` | Build engine and car prototypes | motor_a gets explicit new engine; motor_b holds untouched prototype; car links constructor | literal serial 1, builds 1, assemblies 0 |
| R05 | `examples/pbi_constructor_depth_test.bas:86–95` | Explicit new car twice | Derive both motors then construct cars | assembled 1 and 2, two assemblies |
| R06 | `examples/pbi_constructor_depth_test.bas:97–108` | Nested motor_a | Keep built 1; reset in order | builds still 1, motor_a serials 2 and 4 |
| R07 | `examples/pbi_constructor_depth_test.bas:110–117` | Nested motor_b | Reset uninstantiated prototype too, never add built | serials 3 and 5, has built false |
| R08 | `examples/pbi_constructor_depth_test.bas:119–126` | After both cars | Check builds and print three totals | builds 1, assemblies 2, serials 5 |

## 6. Calls & error propagation

Local calls as above; builtins append/count/has/string/print. `field_or` is an explicit safe branch, not an error trap. No error handlers.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–08 | Source prototypes and call sequence | 14 ok lines then three totals, byte-exact golden |
| V02 | 02–03 | Present and absent field; equal and unequal check values | Stored value or supplied -1; exact ok and MISMATCH formats |

## 8. Open questions, dead code & risks

Lines 1–29,49–53,74–76,89–92,97–98,103–106,110–114,119–121 are commentary, not alternative behavior.
