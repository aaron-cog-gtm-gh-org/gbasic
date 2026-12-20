# xml_find_paths_test — XML mini-path navigation

## 1. Identity & Role

Wave 0, batch `wave-0-29-xml`. Source: `examples/xml_find_paths_test.bas`.
Target: `org.gbasic.migration.examples.XmlFindPathsTest`. The example suite
runs it as a top-level script to characterize branching child paths,
document order, missing matches, and refusal boundaries. It calls the native
`xml` module and its own `texts(list)` function. Stdout oracle:
`examples/xml_find_paths_test.out`.

## 2. Entry Contract

Top-level execution starts at `examples/xml_find_paths_test.bas:6`; there
is no explicit main, external argument reader, stdin read, or file access.
`texts(list)` takes an array of elements, does not mutate it, and returns a
string (lines 10–16). `error.message` is read only after the two attempted
over-limit calls; each error is then cleared. Success prints 18 lines and
exits successfully despite the two handled XML errors.

## 3. Files, Keys & Record Layouts

No files, channels, keys, or locks. The inline root `a` (line 8) has child
elements in this order: `s(x=0)`, `s(n=1,n=2)`, `t(n=t)`,
`s(n=3,g(n=deep))`. Each element supplies `name`, `qname`,
`ns`, `attrs`, and ordered `children`; `find_all` returns an ordered
array of matching element records, never a joined text string.

## 4. Precision, Date & Quirk Notes

No date or decimal calculation. Counts are exact and `all[0]` is the first
result. Each nonempty slash-delimited step matches immediate element
children by case-sensitive local name or `*`; slash runs are separators,
not descendant search. `find` returns the first full match in document
order or `unknown`; `find_all` returns all full matches or an empty array.
Limits are 1,023 bytes (not character count) and 64 nonempty steps, with byte
validation first (`src/modules/xml.c:765-879`).

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| PATH-R01 | `examples/xml_find_paths_test.bas:6-16` | Entry / helper call | Load module, parse fixture; helper starts with empty text and appends bracketed `xml.text(e)` per element; zero iterations leave it empty | Helper returns concatenation without separators |
| PATH-R02 | `examples/xml_find_paths_test.bas:18-22` | Find-all queries | Walk every reached parent; select literal or wildcard children | `s/n: [1][2][3]`; `*/n: [1][2][t][3]`; `s/*: [0][1][2][3][deep]`; `s/g/n: [deep]`; `s: 3` |
| PATH-R03 | `examples/xml_find_paths_test.bas:24-26` | Find queries | Take the first full match, including when first `s` has no `n` | `find s/n: 1`; `find s/g/n: deep`; `find */n: 1` |
| PATH-R04 | `examples/xml_find_paths_test.bas:28-31` | Missing step at root or after a valid step | Test `is_unknown(find(...))`, count `find_all(...)` | `find n misses: true`; `find_all n: 0`; `find s/q misses: true`; `find_all s/q: 0` |
| PATH-R05 | `examples/xml_find_paths_test.bas:33` | Repeated and edge slashes | Query `//s//n//`, equivalent to `s/n` | `//s//n//: [1][2][3]` |
| PATH-R06 | `examples/xml_find_paths_test.bas:35-44` | Each of `s/n`, `*/n`, `s/*`, `s/g/n`, `t/n`, `s/x`, `*`, `*/*`, `*/*/n` | Set `agree=true`; compare text of first match from each verb. If unequal, set `agree=false` and print `differs: <path>`; otherwise leave state unchanged | All nine agree, no difference lines; prints `find is find_all's first for each: true` |
| PATH-R07 | `examples/xml_find_paths_test.bas:47-51` | `repeat("s/",64)+"n"` has 65 steps | Arm resume-next; `xml.find` raises, resume next statement, print and clear error | `65 steps: xml.find: the path has more than 64 steps` |
| PATH-R08 | `examples/xml_find_paths_test.bas:52-54` | `repeat("x",1024)` has 1,024 bytes | `xml.find_all` raises, resume next statement, print and clear error | `1024 bytes: xml.find_all: the path is 1024 bytes, and a path may be at most 1023` |
| PATH-R09 | `examples/xml_find_paths_test.bas:56-57` | 64-step `repeat("s/",63)+"n"` and 1,023-byte `repeat("x",1023)` | Both pass limits and have no full match | `64 steps: true`; `1023 bytes: 0` |

## 6. External Calls & Error Propagation

`xml.parse`, `xml.find`, `xml.find_all`, and `xml.text` are native.
Helpers/builtins are `texts`, `string`, `count`, `is_unknown`,
`repeat`, `print`, and `error.clear`. Before line 47 a failure is
unhandled; thereafter `on error goto next` resumes the next statement, not
a fallback query or a retry. The two limit errors use domain `xml`, code
5001. A normal query miss does not raise or overwrite a result with an error.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded records | Expected outputs & mutations |
|---|---|---|---|
| PATH-V01 | PATH-R01–R09 | Run inline tree with no args | Exact `examples/xml_find_paths_test.out`; errors are cleared after printing |
| PATH-V02 | PATH-R01, R02, R03, R05, R06 | Use line 8 tree and query `s/n`, `s/g/n`, `*/n`, `s/*`, `//s//n//`, and agreement array | Ordered texts in golden lines 1–8 and 13–14; compare first result for each path in the array |
| PATH-V03 | PATH-R01, R04 | Relative paths `n`, `s/q`; supplemental empty and slash-only paths; call helper on an empty array | For each, single result `unknown`, all results empty; helper returns `""` |
| PATH-V04 | PATH-R07–R09 | 65 vs. 64 steps and 1,024 vs. 1,023 ASCII bytes | Exact messages / no-match results in golden lines 15–18 |
| PATH-V05 | PATH-R08 | Supplemental `find_all` path: 512 copies of `é` | Same 1,024-byte error as golden line 16 after its label; 512 characters do not make it legal |

## 8. Open Questions, Dead Code & Risks

Lines 40–41 are a regression signal, not dead code: reachable if the
implementations disagree, but not with the correct runtime and these inputs.
Comments at lines 1–5, 23, 27, 32, 34, 46, and 55 are non-executable.
Do not skip a matching parent with children after a previously matched
parent fails to complete the whole path. The native module calls the
single-result verb `xml.find`, not `xml.find_one`.
