# xml_hard_cases_test — XML tree characterization

## 1. Identity & Role

Wave 0, batch `wave-0-29-xml`. Source: `examples/xml_hard_cases_test.bas`.
Target: `org.gbasic.migration.examples.XmlHardCasesTest`. The example
suite runs this top-level script to pin parser and encoder behavior for
mixed content, whitespace, namespaces, comments, entities, and CDATA.
Stdout oracle: `examples/xml_hard_cases_test.out`.

## 2. Entry Contract

Top-level execution starts at `examples/xml_hard_cases_test.bas:17`; no
argument processing, stdin, exports, or persistent globals. Reads a single
fixture and parses a second inline string. Successful execution prints
25 lines and does not modify files. No error trap is installed.

## 3. Files, Keys & Record Layouts

The read-only file reference `src {file}` names repository-relative
`examples/fixtures/xml/hard_cases.xml`; `read(src)` obtains its contents
before strict in-memory parse (source lines 19–20). No keyed files,
locking, retries or writes. Fixture root `root` has attributes
`xmlns:ns`, `attr`, `ns:qattr` in that order, with values
`urn:example`, `plain`, `qualified`. Its ten child element names in
order are `mixed`, `entities`, `cdata`, `empty`, `spaced`,
`qualified`, `nested`, `utf8`, `dup`, `dup`. The namespace child
has `name=qualified`, `qname=ns:qualified`, and `ns=urn:example`.
The in-memory `s` fixture has ordered attribute keys `xmlns:r`, `id`,
`r:id`. Parsed children may hold element records or text strings;
comments are not a third child type (fixture lines 2–13).

## 4. Precision, Date & Quirk Notes

No dates or decimal arithmetic. `len` counts array members, and
`for each c, i` enumerates from index 0. `encode(d.attrs)` is the
generic JSON encoding builtin, not the XML encoder. Default XML parse
discards whitespace-only runs in elements that have no direct
non-whitespace text, not mixed-content separators. Adjacent text/CDATA
becomes ordinary stored text. `xml.text` concatenates descendant text in
order and trims the aggregate; `xml.encode` uses stored text rather than
that trimmed projection (`src/modules/xml.c:481-557,881-942,982-1090`).

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| HARD-R01 | `examples/xml_hard_cases_test.bas:17-22` | Entry | Load XML, create file reference, read it, parse XML, read local and qualified root names | `root: root qname=root` |
| HARD-R02 | `examples/xml_hard_cases_test.bas:28-31` | Root and inline record available | JSON-encode ordered attribute records; keep qualified and unqualified attribute names distinct | `attrs: {"xmlns:ns":"urn:example","attr":"plain","ns:qattr":"qualified"}`; `both ids: {"xmlns:r":"urn:r","id":"plain","r:id":"rel"}` |
| HARD-R03 | `examples/xml_hard_cases_test.bas:36-44` | Iterate root children | Print count; for records print index, local name, qname and trimmed descendant text. Otherwise print `<index> text [<stored text>]` | `children: 10` and golden lines 5–14, all element rows; text branch is not taken on this fixture |
| HARD-R04 | `examples/xml_hard_cases_test.bas:46,48,50,52,54-58` | After enumeration | Print heading; check mixed, entities, CDATA, spaced, UTF-8, deep, empty in that order via child paths; count duplicate element matches | Golden lines 15–23: mixed `text bold tail ital end`; entities `& < > " é A`; CDATA `raw <not> parsed & kept`; spaced `leading and trailing`; UTF-8 `héllo — 日本語`; deep `deep`; empty `[]`; duplicate count 2 |
| HARD-R05 | `examples/xml_hard_cases_test.bas:60-64` | After text report | Print heading and compact-encode the original parsed root | Golden lines 24–25, including escaped CDATA and original three spaces on either side of the spaced element's text |

## 6. External Calls & Error Propagation

Native calls: `xml.parse`, `xml.find`, `xml.find_all`, `xml.text`,
`xml.encode`. Builtins: `read`, generic `encode`, `len`, `type`,
`string`, and `print`. File read or parse errors are unhandled; so is a
failed expected path followed by `xml.text(unknown)`. No external
services are invoked.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded records | Expected outputs & mutations |
|---|---|---|---|
| HARD-V01 | HARD-R01–R05 | Run with existing fixture and inline `s` document | Exact `examples/xml_hard_cases_test.out`; no fixture mutations |
| HARD-V02 | HARD-R02, R03 | Parse root fixture and `<s xmlns:r="urn:r" id="plain" r:id="rel"/>` | Ordered attribute objects from golden lines 2–3; ten children, no comment or indentation nodes |
| HARD-V03 | HARD-R03 | Supplemental child-list input from `<root>left<b>bold</b>right</root>` | `children: 3`; `0 text [left]`; `1 elem b qname=b text=[bold]`; `2 text [right]` |
| HARD-V04 | HARD-R04, R05 | Fixture mixed/entity/CDATA/spaced/UTF-8/deep/empty/duplicate nodes | Golden lines 15–25, including `<spaced>   leading and trailing   </spaced>` in encoded output and `spaced:   [leading and trailing]` in text report |
| HARD-V05 | HARD-R01 | Fixture path missing, or malformed input `<r>` (supplemental) | Unhandled read or parse failure before root report; no success output |

## 8. Open Questions, Dead Code & Risks

The else path at lines 41–42 is reachable for a different document, but
the tracked root has no stored direct text nodes. Comments at source
lines 1–16, 24–27, 29, 33–35, 47, 49, 51, 53, and 61–63 are
non-executable. Preserve original attribute ordering even if a Java parser
returns a sorted or unordered attribute collection. Do not serialize the
source bytes directly: that would preserve comments, CDATA syntax, and
indentation intentionally absent from the golden.
