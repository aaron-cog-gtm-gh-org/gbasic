# comparison_lens_test

## Identity & role
Wave 0, `examples/comparison_lens_test.bas`. Direct suite caller:
`tests/run_examples.sh:174`. Exercises caseless, rounded and calendar lenses
without library dependencies.

## Entry contract
Top-level code, no CLI parameters or session globals. No I/O except stdout;
normal fallthrough.

## Files, keys & record layouts
None. Same-stem golden holds stdout.

## Precision, date & quirk notes
1.234, 1.23 and 1.24 are exact decimals; round both sides to two places,
ties away from zero. `!>` negates greater-than and `!<` negates less-than
for these ordered operands. Day drops clock; month additionally drops day;
year additionally drops month. The comparison lens truncates both operands
and parses date text before comparison; there are no time zones.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result if true |
|---|---|---|---|---|
| CL-R01 | 1–7 | Declarations | Both `rounded` and `rounded to` take n, round left and right, and dispatch the operator | No output |
| CL-R02 | 9–12 | `Bob` caseless = `bob` | Normalize both | caseless equals |
| CL-R03 | 13–15 | `Bob` caseless != `alice` | Normalize both, test inequality | caseless not equals |
| CL-R04 | 17–23 | 1.234 rounded = 1.23 | Compare 1.23 to 1.23 | rounded equals |
| CL-R05 | 24–26 | 1.234 rounded <= 1.23 | Same rounded pair | rounded less or equal |
| CL-R06 | 27–29 | 1.234 rounded >= 1.23 | Same rounded pair | rounded greater or equal |
| CL-R07 | 30–32 | 1.234 rounded < 1.24 | 1.23 < 1.24 | rounded less |
| CL-R08 | 33–35 | 1.24 rounded to > 1.234 | 1.24 > 1.23 | rounded to greater |
| CL-R09 | 36–38 | 1.234 rounded to !> 1.23 | Not greater than equal | rounded not greater |
| CL-R10 | 39–41 | 1.24 rounded to !< 1.234 | Not less than smaller | rounded not less |
| CL-R11 | 43–50 | 2026-05-15 14:30:20 day = 2026-05-15 | Parse dates, strip time | same day |
| CL-R12 | 51–53 | Same base day < 2026-05-16 | Compare days | day less |
| CL-R13 | 54–56 | Same base month = 2026-05 | Compare year/month | same month |
| CL-R14 | 57–59 | Same base month < 2026-06 | Compare year/month | month less |
| CL-R15 | 60–62 | Same base year = 2026 | Compare years | same year |
| CL-R16 | 63–65 | Same base year < 2027 | Compare years | year less |

Each false case skips its print and continues; all conditions succeed for
the source's fixed data.

## External calls & error propagation
`round`, `compare`, `print`, date assignment and builtin lenses; no trap.
`src/eval.c:9379-9464` maps precision names, parses text and truncates
datetimes; insufficient precision is refused by the interpreter but not
reachable with these literal operands.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| CL-V01 | CL-R01–16 | Fixed source | All fourteen lines (tracked golden) |
| CL-V02 | CL-R01, CL-R04–10 | Component normalize 1.235 and -1.235 with n=2; test ordered and equal pairs | 1.24 and -1.24; operators honor equality and reversal |
| CL-V03 | CL-R02–03, CL-R11–16 | Compare different text/day/month/year and reverse pairs | Equality false and less-than false on reversed pairs |

## Open questions, dead code & risks
No missing dependencies or dead executable statements; Java need not expose a
general-purpose BASIC lens grammar.
