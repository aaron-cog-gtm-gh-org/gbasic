# OwnershipStakesTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); explicit `program main(args)` in `examples/ownership_stakes_test.bas:12-53`; Java target `org.gbasic.migration.examples.OwnershipStakesTest`. It loads `stdlib/ownership.bas` by relative path (`:13`), parses two tracked EDGAR XML fixtures with `ownership.stake` (`:15-16`), prints a field check for each (`:18-26`), stacks both into an events frame with `ownership.stakes` (`:29-33`), and stacks two synthetic records to show a 13G→13D flip (`:36-52`). Callees: `ownership.stake`, `ownership.stakes` (spec `docs/specs/ownership.md`; Java `org.gbasic.migration.stdlib.Ownership`), builtins `string`, `count`. No callers.

## 2. Entry Contract

- `args`: bound, never read (`:12-53`). Java `main(String[] args)` ignores it.
- Fixture paths are literal and relative (`:15-16`): `examples/fixtures/edgar/sc13g_trinity_novus_sample.xml` and `examples/fixtures/edgar/sc13d_trinity_perceptive_sample.xml`. `xml.parse_file` resolves them against the process working directory, not the source file's directory, so the native program only succeeds when run from the repository root (`GBASIC_PATH=stdlib ./gbasic examples/ownership_stakes_test.bas`). Java resolves them against system property `gbasic.repo.root` (falls back to the working directory), and `run(Path cwd, out, err)` takes the base explicitly.
- Exit: 0 on completion; 1 with one `runtime error at …` line on stderr if either `stake` raises (no stdout is printed before line 15-16 complete).

## 3. Files, Keys & Record Layouts

- Reads two XML files (read-only). No writes, stdin, or environment.
- `stake` row fields (assignment order): `form`, `amended`, `filer`, `percent`, `issuer_name`, `issuer_cik`, `cusip`, `event_date`, `filed` (`stdlib/ownership.bas:237-…`). `filed` is the caller's ISO string (`"2026-03-06"`, `"2026-05-04"`), not read from XML.
- Synthetic records (`:36-45`): `form`, `filer` `"Rivendell Capital LP"`, `percent` exact decimals `6.5`/`8.2`, `filed` `"2026-01-15"`/`"2026-04-02"`, `amended` false, `issuer_cik` `"0001234567"`, `issuer_name` `"Acme Robotics Inc."`, `cusip` `"000000AA1"`, `event_date` `"01/10/2026"`/`"03/28/2026"`.
- `stakes` frame: record of parallel columns `filer,form,percent,filed,amended,issuer_cik,issuer_name,cusip,event_date`, rows in caller order.
- Stdout bytes pinned by `examples/ownership_stakes_test.out` (UTF-8, LF, 14 lines).

## 4. Precision, Date & Quirk Notes

`percent` values are exact decimals from the XML text (`5.99`, `9.9`) and from literals (`6.5`, `8.2`); Java keeps them as `GbNumber` DECIMAL (BigDecimal), never double. `string(percent)` uses canonical display (`5.99`, `9.9`). `issuer_cik`/`cusip` stay strings (leading zeros kept). `amended` prints `true`/`false`. Dates are plain strings; no date arithmetic. `string(a = "13G" and b = "13D")` prints `true`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| OST-R01 | `:13` | Program start | Load `ownership` from `../stdlib/ownership.bas` relative to the source | No output |
| OST-R02 | `:15`, `stdlib/ownership.bas:226-236` | 13G fixture parses, submissionType contains `13G` | `g = stake(..., "2026-03-06")` | none yet |
| OST-R03 | `stdlib/ownership.bas:228-231` | Parsed XML lacks `headerData/submissionType` text | `error` raised | stderr `runtime error at examples/../stdlib/ownership.bas:230:13: ownership.stake: not a structured 13D/13G filing (no headerData/submissionType; pre-2025 text filings are out of scope)`; exit 1 |
| OST-R04 | `stdlib/ownership.bas:232-236` | submissionType contains neither `13D` nor `13G` | `error` raised | stderr `runtime error at examples/../stdlib/ownership.bas:235:13: ownership.stake: submissionType 'TYPE' is not a Schedule 13D or 13G`; exit 1 |
| OST-R05 | `:16` | 13D/A fixture parses | `d = stake(..., "2026-05-04")` | none yet |
| OST-R06 | `:18-26` | Both stakes succeeded | Concatenate fields; `string()` for percent/amended | Lines 1-8 of the golden |
| OST-R07 | `:29-33` | — | `ev = stakes([g, d])`; `count(ev["form"])` = 2 | `== events frame …`, `rows=2 forms=13G,13D`, filers, `percents=5.99 \| 9.9` |
| OST-R08 | `:36-46` | — | `flip = stakes([g_syn, d_syn])` | `== synthetic flip (same filer) ==` |
| OST-R09 | `:47-51` | `while i < count(flip["form"])`, i = 0,1 | Print `filed form percent% filer` per row | `2026-01-15 13G 6.5% Rivendell Capital LP`, `2026-04-02 13D 8.2% Rivendell Capital LP` |
| OST-R10 | `:52` | — | `flip["form"][0] = "13G" and flip["form"][1] = "13D"` | `flip visible: 13G->13D ? true` |
| OST-R11 | `:15`, `stdlib/ownership.bas:227` | Fixture absent (run from a directory other than the repo root) | `xml.parse_file` fails | stderr `runtime error at examples/../stdlib/ownership.bas:227:9: xml: failed to load external entity "examples/fixtures/edgar/sc13g_trinity_novus_sample.xml"`; exit 1, empty stdout |
| OST-R12 | `stdlib/ownership.bas:227` | Fixture present but not well-formed XML | `xml.parse_file` fails | Native: `…ownership.bas:227:9: xml: <libxml2 message> (line L, column C)`; Java: same location prefix, StAX message text; exit 1 |

## 6. External Calls & Error Propagation

No `on error`; every `stake` refusal propagates to the top level and ends the program with exit 1 and a single stderr line. The location prefix names the library path as the native interpreter spells it (`examples/../stdlib/ownership.bas` when run as `./gbasic examples/ownership_stakes_test.bas`; absolute if the program path is absolute). The Java port prints the repo-root spelling. `stakes` performs no validation on these inputs.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| OST-V01 | R01-R10 | Repo root, tracked fixtures | Stdout = `examples/ownership_stakes_test.out` |
| OST-V02 | R01-R10 | Same, via `run(repoRoot, out, err)` | Golden stdout, empty stderr, exit 0 |
| OST-V03 | R11 | Empty working directory | Empty stdout; R11 stderr; exit 1 |
| OST-V04 | R03 | 13G fixture `<edgarSubmission><formData/></edgarSubmission>` | Empty stdout; R03 stderr; exit 1 |
| OST-V05 | R04 | 13G fixture with `<submissionType>13F-HR</submissionType>` | R04 stderr with `13F-HR`; exit 1 |
| OST-V06 | R12 | 13G fixture `<edgarSubmission><headerData>` (truncated) | One located stderr line, no stack trace; exit 1 |
| OST-V07 | R08 | Synthetic helpers | `percent` DECIMAL 6.5 / 8.2 |

## 8. Open Questions, Dead Code & Risks

No dead code. R12's diagnostic text comes from libxml2 natively (e.g. `Premature end of data in tag headerData line 1 (line 2, column 1)`); the Java XML parser cannot reproduce libxml2 wording, so only the location prefix and exit status are pinned. Native error locations depend on how the program path is spelled on the command line; Java pins the documented repo-root invocation.
