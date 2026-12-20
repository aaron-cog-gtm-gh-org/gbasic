# mdna_sections_test

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/mdna_sections_test.bas`](../../examples/mdna_sections_test.bas) unless otherwise specified.

Standalone filing extraction demonstration; no caller besides the CLI. The argument array at line 6 is unused. It loads `../stdlib/mdna.bas` (7); extraction uses HTML/XML only, never the loaded LLM adapter. No stdin, globals, or generated artifacts. Exit 0 on success.

The two read-only, CWD-relative paths are `examples/fixtures/edgar/tenk_crox_{2025,2024}_sample.htm`. The text file lines are joined with LF (12–13); section lengths count Unicode code points, not UTF-8 bytes or UTF-16 units.

| Rule | Source lines | Trigger and observable behavior |
|---|---|---|
| MD-R01 | 9–19 | Visit 2025 then 2024. Read entire HTML before printing; then print `== filename ==`, followed by MD&A and risk lines `<label> [<len> chars]: <excerpt>`. |
| MD-R02 | 22–27 | Parse fixed headerless HTML; print the synthetic heading, both lowercase unknown booleans, and whole text length. |
| MD-R03 | 31–48 | Replace LF with ASCII space, split on ASCII space, skip empty fields, add one space only after the first appended field; stop at input end or after n words. Tabs are not delimiters. |

`stdlib/mdna.bas:32–35,40–79` flattens parsed HTML, turns NBSP into ASCII space, chooses the earliest following terminator for each uppercase heading, trims the block, takes through EOF if no terminator, or returns unknown independently if a heading is absent. File read failure is uncaught at 13, status 1; previous stdout, if any, remains. A missing section in an external filing is not the same as the headerless probe: line 16/17 feeds unknown directly to len.

| Vector | Rules | Input → expected |
|---|---|---|
| MD-V01 | MD-R01–03 | Tracked filings: lengths 66675/118498 then 66879/111011 and exact excerpts in `examples/mdna_sections_test.out`. Fixed synthetic: true/true and 51. |
| MD-V02 | MD-R03 | `"  one\n  two three"` with limit 2 → `one two`; `"one\ttwo"` with limit 12 → unchanged; limit 0 → empty. |
| MD-V03 | MD-R01 | Empty fixture directory → no stdout, read refusal at line 13, status 1. |
| MD-V04 | MD-R01 | First filing replaced by HTML with both headers and second missing → first report then status 1; first with no heading → first heading only then status 1. |
| MD-V05 | MD-R01 | UTF-8 BOM before the first filing → skip BOM with located warning [2132] on stderr; read files without modifying them. |
| MD-V06 | MD-R01 | Empty first file → no stdout; `examples/../stdlib/mdna.bas:33:9: xml: could not parse HTML` on stderr and exit 1. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
