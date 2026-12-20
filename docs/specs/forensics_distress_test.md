# forensics_distress_test

## Identity & role
Wave 2 standalone Altman and dilution worked report; no incoming library callers. `examples/forensics_distress_test.bas:39–41` loads `stdlib/forensics.bas` and `stdlib/fundamentals.bas`.

## Entry contract
`program main(args)` receives an array of strings but ignores it; no stdin, shared state or configurable defaults. Run from the repository root (or a directory with the same fixture paths). Success writes UTF-8 LF-terminated stdout, no stderr, and exits 0. Errors are unhandled: the interpreter reports the original location and call stack on stderr, exits 1 and keeps already printed lines.

## Files, keys & record layouts
Read-only relative fixture references; `read_lines` joined by LF, then `decode` to gBASIC values. No channels, record files, locks, or writes. Reads only `examples/fixtures/edgar/companyfacts_CIK0000320193.json`. Model/series outputs are parallel arrays; a temporary price frame contains a date and one exact decimal close.

## Precision, date & quirk notes
`r4` guards unknown then applies round-to-4 and compact native string conversion. Raw ingredients and dilution values use native string conversion (no rounding or padding). Array indexing is zero-based; last_idx only subtracts one from count, with no empty-frame guard.

## Exhaustive business rules & branches
| ID | Source | Trigger / operation | Observable result |
|---|---|---|---|
| DST-R01 | `examples/forensics_distress_test.bas:6–13,43–49` | Load/decode Apple; take the last end in Altman book frame. | Print book heading with fiscal end. |
| DST-R02 | `examples/forensics_distress_test.bas:15–37,50–53` | First matching series row with both requested end and FY; return unknown when series missing or traversal exhausted; round non-unknown ratios. | Print X1–X4, score, zone and seven raw ingredients. |
| DST-R03 | `examples/forensics_distress_test.bas:55–62` | Use exact decimal 250.0 at book period end only; take last classic row. | Classic heading and X4 market/X5 sales, score, zone. |
| DST-R04 | `examples/forensics_distress_test.bas:64–70` | Take last dilution row. | Print current/prior dates, both shares/change, SBC, buybacks and net. |

## External calls & error propagation
`stdlib/forensics.bas:441–639` owns Altman ratios, zone thresholds, price matching and dilution. `fundamentals.series` resolves concepts. Read/decode refusal points to helper line 8 and call line 43. Missing series alone returns unknown; selecting a row in an empty frame is fatal. No traps.

## Test-vector seed table
| Vector | Rules | Input and expected output |
|---|---|---|
| DST-V01 | DST-R01–04 | Tracked Apple fixture: grey Z''=2.3078; safe classic 10.0276; share change -343526000 and net 77848000000; `examples/forensics_distress_test.out`. |
| DST-V02 | DST-R02–04 | Missing retained earnings: render component, both scores/zones and ingredient as unknown; other classic ratios and dilution remain unchanged. |
| DST-V03 | DST-R01, DST-R04 | Missing/malformed file: no stdout and located helper refusal. Empty frame: no stdout and index refusal at 48:17. Single FY 2024-12-31 with assets 2147483648: both Altman sections print with exact raw assets, then dilution refuses at 67:38. |

## Open questions, dead code & risks
No deferred adapter or dead executable source. Empty adjacent-year output may first refuse in dilution after the Altman sections.
