# forensics_beneish_test

## Identity & role
Wave 2 standalone Beneish worked example and unknown-propagation check; no incoming library callers. `examples/forensics_beneish_test.bas:6–7` loads `stdlib/forensics.bas`.

## Entry contract
`program main(args)` receives an array of strings but ignores it; no stdin, shared state or configurable defaults. Run from the repository root (or a directory with the same fixture paths). Success writes UTF-8 LF-terminated stdout, no stderr, and exits 0. Errors are unhandled: the interpreter reports the original location and call stack on stderr, exits 1 and keeps already printed lines.

## Files, keys & record layouts
Read-only relative fixture references; `read_lines` joined by LF, then `decode` to gBASIC values. No channels, record files, locks, or writes. `examples/fixtures/edgar/beneish_boeing_fixture.json` is a Company Facts record with a `facts.us-gaap` concept map; `beneish` returns parallel columns indexed from zero.

## Precision, date & quirk notes
Period strings are printed unchanged. Round only the eight printed ratios (3 places) and M-scores (2); native compact `string` strips insignificant trailing zeros. Composite inputs are exact decimal literals, including 1.110; booleans print lowercase.

## Exhaustive business rules & branches
| ID | Source | Trigger / operation | Observable result |
|---|---|---|---|
| BEN-R01 | `examples/forensics_beneish_test.bas:9–17` | Read Boeing, compute Beneish, take first FY pair. | Print header, prior/current ends, DSRI/GMI/AQI/SGI then DEPI/SGAI/LVGI/TATA, then score and unrounded model flag. |
| BEN-R02 | `examples/forensics_beneish_test.bas:19–22` | Score the literal DSRI=.814, GMI=1.556, AQI=.608, SGI=.755, DEPI=.801, SGAI=1.110, LVGI=.878, TATA=.044. | Second header, MSCORE=-2.53. |
| BEN-R03 | `examples/forensics_beneish_test.bas:24–31` | Independently reread fixture; remove only PropertyPlantAndEquipmentNet and recompute. | Print that DSRI is known but AQI, DEPI, M-score and flag are unknown. File remains unchanged. |
| BEN-R04 | `examples/forensics_beneish_test.bas:32–33` | Score all ones except AQI unknown. | Print true for the unknown score. |

## External calls & error propagation
`stdlib/forensics.bas:208–339` owns the eight formulas, missing/zero input handling, weighted composite and strict > -1.78 flag. Missing or malformed fixture stops at line 11 (or at line 25 if the second read fails); an empty frame stops at line 14, after the first header. No traps.

## Test-vector seed table
| Vector | Rules | Input and expected output |
|---|---|---|
| BEN-V01 | BEN-R01–04 | Tracked fixture and fixed literals: complete `examples/forensics_beneish_test.out`, including -2.95/false; fixture byte-identical afterward. |
| BEN-V02 | BEN-R01 | Missing fixture: no stdout, located read refusal at 11:5; valid empty Company Facts record: first header only, then index refusal at 14:37; Boeing without PP&E: first two lines then `round expects a number` at 15:104. |
| BEN-V03 | BEN-R01, BEN-R03 | Prefix fixture with UTF-8 BOM: unchanged stdout, warnings [2132] at 11:5 and 25:5, exit 0. |

## Open questions, dead code & risks
No deferred adapter or dead executable source; this is a report, not a general Beneish entry point.
