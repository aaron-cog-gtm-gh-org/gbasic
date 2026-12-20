# 06_underwriting — ratios and unknown
Source: [examples/lending_cookbook/06_underwriting.bas](../../examples/lending_cookbook/06_underwriting.bas). Wave 3, standalone `Example06Underwriting`; no inputs, globals, files or adapters. Args unused; exit 0, LF stdout, empty stderr; no local error handler.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| U1 | 13–26, 47–51 | Use USD Money fixtures: loan 240000.00 / value 300000.00, monthly debt 2000.00 / monthly income 6000.00, payment 1498.88 / same income. Ratios are binary64 numbers. `pct` returns literal unknown for unknown; otherwise multiply by exact 100, round to two places, convert with native number formatting, append %. |
| U2 | 27–30 | DSCR uses NOI USD 130000.00 / debt service USD 100000.00. Print rounded to four places (no forced trailing zeros) and compare fresh DSCR with exact 1 using strict greater-than. |
| U3 | 35–44 | Run DTI with nothing income, print is_unknown true and result of three-valued equality with zero (unknown, not false). Repeat is_unknown with USD 0.00 income. |

**Dependencies and vectors.** `stdlib/lending.bas:315–342` returns unknown for non-Money operands or exact zero Money denominators; otherwise converts the two Money display strings to numbers then divides (no currency comparison). U1–U3 unchanged sibling `.out`: 80%, 33.33%, 24.98%, 1.3, true, then true/unknown/true. Direct formatter probe uses unknown since the fixed CLI never passes unknown to `pct`. No side effects.
