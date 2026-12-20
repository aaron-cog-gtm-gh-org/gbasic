# mdna_sections_test

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/mdna_sections_test.bas`](../../examples/mdna_sections_test.bas) unless otherwise specified.

Standalone filing extraction demonstration; no caller besides the CLI. The argument array at line 6 is unused. It loads `../stdlib/mdna.bas` (7); extraction uses HTML/XML only, never the loaded LLM adapter. No stdin, globals, or generated artifacts. Exit 0 on success.

The two read-only, CWD-relative paths are `examples/fixtures/edgar/tenk_crox_{2025,2024}_sample.htm`. The text file lines are joined with LF (12–13); section lengths count Unicode code points, not UTF-8 bytes or UTF-16 units.

`src/eval.c:13446–13487,14602–14607` skips one leading `EF BB BF`, removes one trailing CR from each LF-delimited or final unterminated line, and does not add a final empty line for a terminal LF. Warning [2132] is once per source path/line/column for the execution (`src/eval.c:6265–6288,6337–6340`); both loop iterations use 13:9. The bytes in each line are not UTF-8 validated. `src/modules/xml.c:709–712,1993` hands the joined text to libxml2. In the undeclared-encoding probes, a visible `E9` produces `é` and a `FF` in a comment does not print or raise an error. Valid UTF-8 before the first malformed sequence is decoded normally; the remaining bytes use ISO-8859-1. Java uses `GbFs.readJoinedLines` with a warning scope per invocation and feeds the preserved bytes to `Mdna.sectionsFromHtmlBytes`. This is not a full emulation of HTML encoding detection for arbitrary declarations.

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
| MD-V07 | MD-R01–02 | One filing (either one), or both, start with a UTF-8 BOM → exactly one located [2132], normal two reports and synthetic output, exit 0. |
| MD-V08 | MD-R01–02 | Replace `Results` in first filing with bytes `52 E9 73 75 6C 74 73` → `mdna [21 chars]: ITEM 7. Résults today`, empty stderr, exit 0. |
| MD-V09 | MD-R01–02 | Prepend an HTML comment with a literal `FF` to first filing → unchanged stdout, empty stderr, exit 0. |

Run the [isolated native/Java repro](../aidlc/gbasic-java-migration/evidence-wave-2-09-mdna.md#reproduction) to compare all three streams. In MD-V05 and MD-V07, the warning line is exactly:

```text
warning: read_lines: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools before the first character); it was skipped at examples/mdna_sections_test.bas:13:9 [2132]
```

The program has no dead executable code, external service calls, or unchecked adapter branch.
