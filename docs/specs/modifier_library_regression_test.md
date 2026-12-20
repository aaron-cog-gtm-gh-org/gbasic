# modifier_library_regression_test

## Identity & role
Wave 0, `examples/modifier_library_regression_test.bas`. Calls no other
source unit; `tests/run_examples.sh:166` runs it. Seven libraries are local
to this source.

## Entry contract
Lines 43,80 declare the program with an unused argument array and
fallthrough. No external input or mutable entry parameters. Modifier calls
receive the right-hand input or the left/operator/right triple by value.

## Files, keys & record layouts
None. Output is stdout plus two override warnings on stderr.

## Precision, date & quirk notes
Only ASCII case conversion is used. Assignment and comparison modifier
names are separate namespaces. Unqualified resolution selects a local
definition over an import at line 67 and the later import at line 70;
qualified uses choose the named library. Private definitions are not imported.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| ML-R01 | 1–5,44 | Load private_mods | Define private whisper lowering its input; do not export it | Later unqualified use cannot invoke it |
| ML-R02 | 7–17,45–46 | Load exported_mods/imported_base | Export shout and marker, both uppercase | Registered in assignment scope |
| ML-R03 | 19–29,47–48 | Load first_mods then second_mods | Both export pick; return first/second respectively | Later definition wins |
| ML-R04 | 31–41,49–50 | Load text and stricttext | Export caseless compare; text lowers both, stricttext ignores operator and uses exact equality | Qualified behavior remains distinct |
| ML-R05 | 52–58 | Missing whisper with next-statement handler | Record error; no successful assignment; test error, print then clear; restore stop mode | private modifier unavailable |
| ML-R06 | 60–61 | Assign with exported shout | Uppercase hello | HELLO |
| ML-R07 | 63–68 | Declare local marker then apply | Local LOWER beats imported UPPER | local; override warning 2102 |
| ML-R08 | 70–71 | Assign with unqualified pick | Select second_mods implementation; it ignores input | second; override warning 2102 |
| ML-R09 | 73–76 | text.caseless equality Joe vs joe | Lower both before comparing | qualified text match |
| ML-R10 | 77–80 | stricttext.caseless equality Joe vs joe | Case-sensitive equality false | Skip qualified strict match; normal completion |

## External calls & error propagation
`load` refers only to the in-file definitions. `whisper` refusal is caught
only at lines 52–58. Later failures, if any, would stop; none is reached on
fixed input. The duplicate-export warning is diagnostic, not an error.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| ML-V01 | ML-R01–10 | Fixed loads and operands | Same-stem stdout golden and ordered override warnings for local marker (63:5) and second_mods pick (70:5) |
| ML-V02 | ML-R01–03, ML-R05–08 | Lookup private then exported; try pick after first registration and again after second; compare local and qualified marker | Missing caught, exported upper works, first then second selected, local lower vs qualified upper |
| ML-V03 | ML-R04, ML-R09–10 | Joe/joe (fixed); exact same case; unlike text | Both positive and negative outcomes on the two qualified definitions |

## Open questions, dead code & risks
Line 3 is unreachable via this program; line 78 is skipped by the fixed
input. A second unqualified pick use must not emit a fresh duplicate warning
for the same winning definition (`src/eval.c:11222-11273`).
