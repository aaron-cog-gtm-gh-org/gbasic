# xml_parse_html_test — lenient HTML text extraction

## 1. Identity & Role

Wave 0, batch `wave-0-29-xml`. Source: `examples/xml_parse_html_test.bas`.
Target: `org.gbasic.migration.examples.XmlParseHtmlTest`. The example
suite uses this CLI program to characterize native HTML recovery and
whole-document text extraction for an EDGAR inline-XBRL filing and a
malformed string. Stdout oracle: `examples/xml_parse_html_test.out`.

## 2. Entry Contract

`program main(args)` ignores its CLI argument array
(`examples/xml_parse_html_test.bas:8-27`). The internal function
`report_sentinel(label, haystack, needle)` takes three read-only strings;
its only observable effect is printing one status line (source lines
29–35). No stdin, persistent globals, or writes. Success prints six
lines. An absent sentinel prints `MISSING`, not a failing exit status.

## 3. Files, Keys & Record Layouts

Read-only file reference to repository-relative
`examples/fixtures/edgar/tenk_10ka_sample.htm` (source lines 12–13).
`read_lines(p)` supplies sequential strings; `join(..., "\n")` inserts
one LF between lines. No keys, locks, or retries. The HTML parser returns
an ordinary XML node record; the program reads its `name` field and
flattens its `children` via `xml.text`. The second input is the exact
inline string `<html><body><h1>Title<p>Para one<b>bold<i>italic</body>`.
No report file is written.

## 4. Precision, Date & Quirk Notes

No numeric or date calculation: the fiscal date is literal substring text,
not parsed. Native HTML parsing uses recovery and preserves whitespace
runs in its node tree (`src/modules/xml.c:44-50,705-729`). Extraction
concatenates descendant text in document order and trims the aggregate; it
does not insert spaces or newlines at block boundaries. Case-sensitive
substring `find` returns `nothing` for a miss; this is not the
`unknown` returned by an XML navigation miss.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| HTML-R01 | `examples/xml_parse_html_test.bas:8-16` | Entry | Load XML; read filing as lines, rejoin them with LF, parse leniently and compute whole-document text | `root=html` |
| HTML-R02 | `examples/xml_parse_html_test.bas:18-20` | Filing text available | Call `report_sentinel` in order for `SECURITIES AND EXCHANGE COMMISSION`, `For the fiscal year ended March 31, 2026`, and `Emerging growth company`, with labels `sentinel1` through `sentinel3` | `sentinel1=found`, `sentinel2=found`, `sentinel3=found` on checked-in filing |
| HTML-R03 | `examples/xml_parse_html_test.bas:23-27` | After sentinel checks | Parse malformed inline HTML without last `html` close and unclosed heading, paragraph and inline tags; print root and flattened text | `soup_root=html`, `soup_text=TitlePara onebolditalic` |
| HTML-R04 | `examples/xml_parse_html_test.bas:29-35` | Helper called | Find `needle` in `haystack`; on `is_nothing`, append `=MISSING` to label, otherwise append `=found` (including a match at offset zero) | One line per helper call; no state mutation or retry |

## 6. External Calls & Error Propagation

`xml.parse_html` and `xml.text` are native. Builtins are `read_lines`,
`join`, `find` (substring, not XML path), `is_nothing`, and `print`.
File or unrecoverable parser errors are unhandled. The soup does not raise:
its malformed tags are repaired by libxml2. Program logic does not run
scripts, render HTML, or fetch referenced resources.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded records | Expected outputs & mutations |
|---|---|---|---|
| HTML-V01 | HTML-R01–R04 | Run with checked-in filing, inline soup, no arguments | Exact `examples/xml_parse_html_test.out`; no fixture changes |
| HTML-V02 | HTML-R01, R02, R04 | Filing fixture, especially lines 124, 140, 272; the year sentence spans nested inline-XBRL tags | Root `html`; extracted text contains all three exact sentences; golden lines 1–4 |
| HTML-V03 | HTML-R03 | Exact malformed source string from line 23 | Root `html`; flattened text `TitlePara onebolditalic` without inserted separators; golden lines 5–6 |
| HTML-V04 | HTML-R04 | Supplemental direct helper inputs `("probe", "ABC", "ABC")`, then `("probe", "ABC", "abc")` | `probe=found` then `probe=MISSING`; offset zero is a match, case mismatch is a miss |
| HTML-V05 | HTML-R01 | Supplemental missing filing fixture | Unhandled read failure, no success output |

## 8. Open Questions, Dead Code & Risks

The missing sentinel branch at line 31 is reachable but not exercised by
the golden. Comments at source lines 1–7, 11, and 22 are non-executable.
The fixture is not a valid proxy for a strict XML parse or regex stripping:
the sentinel at fixture line 140 crosses multiple tag boundaries. A
dependency-free Java parser choice still needs a fixture-based check;
this example does not establish parity for all HTML, rendering, or
encoding cases.
