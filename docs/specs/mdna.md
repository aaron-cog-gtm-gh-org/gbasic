# Mdna

## Identity & role
Wave 1, `stdlib/mdna.bas`; extracts MD&A and risk factors from SEC filing HTML,
forms deterministic comparison evidence, and gathers/adjudicates analyst
verdicts. Imports xml and llm at lines 26–27. Native witnesses:
`examples/mdna_sections_test.bas`, `mdna_prepass_test.bas`, `mdna_panel_test.bas`.

## Entry contract
Read-only inputs: `text(html_text)`, `sections(html_text)`,
`risk_diff(prior_risk,current_risk)`, `hedge_lexicon()`, `hedge_stats(text)`,
`hedge_rate(text)`, `evidence(prior,current,scorecard)`, four zero-argument
`stance_*` exports, `panel(panelists,sections,evidence)`,
`disagreement(verdicts)`, and `referee(frontier_model,verdicts)`.
No global state, stdout, or direct filesystem I/O. Inputs and outputs are values.

## Files, keys & record layouts
No channels or keys. HTML is supplied as text rather than opened by the library.
The sections record has mdna and risk_factors; panelist rows have name, model,
stance. Verdict frame columns in order: name, candor, stance_read, evasions,
citations, ok. Referee returns verdict, candor, rationale, dissent, ok.
Provider requests are delegated to Llm; tests inject transport and send no data.

## Precision, date & quirk notes
String search and limits are case-sensitive and zero-based, measuring Unicode
code points; exact integers for counts and checked accumulation, inexact division
for ratios/variance. Newlines and tabs in risk sentences become spaces; CR is not
replaced at this stage. The tokenizer separator at line 178 is literal chr(226)
(U+00E2), not a character class for curly punctuation. No dates or currency.

## Business rules & branches

| Rule | Source lines | Trigger and result |
|---|---|---|
| MDN-R01 | stdlib/mdna.bas:32–35 | Parse HTML, get recursive XML text, replace U+00A0 with space. |
| MDN-R02 | stdlib/mdna.bas:38–69 | Search from or after the start marker's end; an out-of-range cursor/missing suffix match yields nothing. Use first uppercase start marker or unknown; trim through earliest later end marker, or through document end if absent. |
| MDN-R03 | stdlib/mdna.bas:73–79 | MD&A goes from ITEM 7. through nearest following ITEM 7A. or ITEM 8.; risks use ITEM 1A. through ITEM 1B. or ITEM 2. Return mdna before risk_factors. |
| MDN-R04 | stdlib/mdna.bas:98–127 | Drop empty tokens when recombining literal-space splits. Flatten LF/tab; split only on period-space, normalize each fragment, remove optional terminal period and trim, discard fragments shorter than 25 code points, keep each sentence's first occurrence. |
| MDN-R05 | stdlib/mdna.bas:132–154 | If either input is not text return unknown for all seven fields. Otherwise diff unique sentences; count common, preserve current order for added and prior order for removed. |
| MDN-R06 | stdlib/mdna.bas:160–194 | Return the literal ordered lexicon at 161–170. Lowercase text and replace each literal separator at 175–179 with space in order, then split literal spaces. |
| MDN-R07 | stdlib/mdna.bas:198–224 | Non-text yields all unknown. Count each nonempty token, count exact matches in lexicon, return hedge/total if total>0, unknown rate otherwise; hedge_rate selects rate alone. |
| MDN-R08 | stdlib/mdna.bas:233–251 | Compute risk diff and prior/current hedge stats, subtract prior rate from current only if both known, return risk lists/counts, hedge stats/shift and opaque scorecard in source order. |
| MDN-R09 | stdlib/mdna.bas:267–281 | Return literal bullish, skeptical short seller, forensic accountant and CIO referee instruction strings respectively. |
| MDN-R10 | stdlib/mdna.bas:285–307 | Render empty snippet for non-text; cap text at first 6000 code points. User prompt includes labeled MD&A, risk_added_count, risk_removed_count, hedge_shift, scorecard and literal JSON schema in that order; evidence values use string display. |
| MDN-R11 | stdlib/mdna.bas:317–350 | In panelist order ask_json(model,stance,prompt). Unknown response => false ok and four unknown fields; otherwise true even if fields are missing. Never omit a panelist on malformed JSON. |
| MDN-R12 | stdlib/mdna.bas:355–376 | Filter candor to numbers; fewer than two => unknown. Accumulate left-to-right from exact zero; m=sum/n; sum squared deviations in original order then divide by n (population variance). |
| MDN-R13 | stdlib/mdna.bas:382–394 | Referee prompt lists each name, candor, stance_read and evasions in row order, not citations or raw filing; append exact second JSON schema. |
| MDN-R14 | stdlib/mdna.bas:396–402 | Ask frontier model with referee stance and prompt; unknown yields four unknowns and false, otherwise extract each field and set ok true. |

## External calls & error propagation
Llm.ask_json determines malformed/unmarshalable response (including its own
corrective retry). Neither panel nor referee catches provider, indexing or
parse errors. Successfully decoding a non-record scalar is not the same as
receiving unknown; subsequent field indexing can raise.

## Test-vector seeds

| Vector | Rules | Fixture and expected |
|---|---|---|
| MDN-V01 | R01–R03 | No uppercase heading => both unknown; uppercase ITEM 7. nearest before ITEM 7A.; missing risk end => section extends to EOF; non-breaking spaces normalize. |
| MDN-V02 | R04–R05 | Repeated prior/common sentences plus 2 additions and one removal from native prepass fixture; ordered lists, counts 2 added/1 removed/3 common. Nontext => unknown in every field. |
| MDN-V03 | R06–R08 | Native hedgy sample yields 0.5 and plain sample 0; punctuation-only text counts zero with unknown rate; preserve scorecard. |
| MDN-V04 | R09–R12 | On mocked providers with scores 80,35,50 and malformed text, retain four rows (false plus unknown for last), variance 350; incomplete response fields stay unknown without clearing ok. Capture request and test snippet cap. |
| MDN-V05 | R09, R13–R14 | Mocked referee returns lean negative,45, rationale and dissent; malformed answer yields unknown fields/false. Fewer than two numeric candor values yields unknown. |

## Open questions, dead code & risks
Extraction is a heuristic, not a parser of filing sections. Large real HTML
fixtures exercise text length and parser differences. No network calls for parity.
