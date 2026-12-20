# MD&A pre-pass witness — Wave 2

## Identity, files and entry
`examples/mdna_prepass_test.bas:5–52` is a standalone stdout-only demo except for two reads at 8–11, in order: `examples/fixtures/edgar/tenk_crox_2024_sample.htm` and `tenk_crox_2025_sample.htm` in the same directory, relative to working directory. Joins lines with literal LF and passes the resulting HTML to the integrated Mdna section extractor. No consumed args or stdin, writes, network, or global state. No error traps on unresolved files or delegated errors.

## Rules, formatting and evidence

| Rule | Source (same path) | Trigger and result |
|---|---|---|
| PRE-01 | 8–17 | Extract prior/current sections; compare risk_factors. Print prior/current sentence counts, then added/removed/common counts. |
| PRE-02 | 19–25 | From each MD&A compute hedge and total word counts and binary64 rate. Display round(rate × 10000,0), then round((current−prior) × 10000,0), using native number text. |
| PRE-03 | 27–38 | Diff the two literal synthetic paragraphs. Print counts, added sentences in current order prefixed `ADDED: `, then removed in prior order prefixed `REMOVED: `. |
| PRE-04 | 40–43 | Show the literal hedgy and plain samples' rounded per-10k densities. |
| PRE-05 | 45–51 | Pass prior/current plus supplied scorecard (exact decimals 0.08, −1.78, two red_flags) to evidence; print risk added/removed, rounded per-10k hedge shift and preserved scorecard fields. |

## Test vectors and risks
PRE-01–05: `GBASIC_PATH=stdlib ./gbasic examples/mdna_prepass_test.bas` from repo root, exact stdout `examples/mdna_prepass_test.out`, empty stderr, status 0. PRE-03 expects two additions, one removal, three common; PRE-04 expects 5000 vs 0; PRE-05 scorecard contains m_score=-1.78 and 2 red flags. No live SEC inputs or independent HTML normalization.
