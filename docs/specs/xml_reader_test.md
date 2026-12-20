# Program Deep Specification: `examples/xml_reader_test.bas`

## 1. Identity & Role

- **Program name:** `xml_reader_test`
- **Source path:** `examples/xml_reader_test.bas`
- **Golden oracle:** `examples/xml_reader_test.out` (14 lines, UTF-8, LF)
- **Migration wave / batch:** Wave 0 / `wave-0-30-xml`
- **Target Java class:** `org.gbasic.migration.examples.XmlReaderTest`
- **Domain:** Streaming pull XML reader (`xml.reader`, `xml.read`, `xml.close`) — event stream (`element`, `text`, `end`), depths, per-node line numbers (including `end` reporting the element's start-tag line), whitespace-only text skipping, idempotent double close, and temp file lifecycle.
- **Callers:** Standalone CLI entry point (`program main(args)`).
- **Callees / modules:** Native module `xml` (`xml.reader`, `xml.read`, `xml.close`); builtins `exists`, `delete`, `write`, `is_nothing`, `has`, `print`, `string`.

## 2. Entry Contract

- **Entry point:** `program main(args)` (`examples/xml_reader_test.bas:15-53`).
- **Parameters:** `args` (unread).
- **Side effects:** Creates `examples/tmp_xml_reader.xml` (deleting any pre-existing copy first), reads it through `xml.reader`, and deletes `examples/tmp_xml_reader.xml` before exit.
- **Exit behavior:** Normal exit (status 0) after writing 14 LF-terminated UTF-8 lines to stdout.

## 3. Files, Keys & Record Layouts

### Temp file
- `examples/tmp_xml_reader.xml`: written with 8-line UTF-8 XML:
  ```xml
  <catalog>
    <book id="b1">
      <title>XML</title>
    </book>
    <book id="b2">
      <title>Streaming</title>
    </book>
  </catalog>
  ```
- Deleted at `examples/xml_reader_test.bas:52` (no leftover file after run).

### Event record layout (`src/modules/xml.c:1132-1194`)
- **`element` event:** `{ kind: "element", depth: <long>, line: <long>, name: <local>, qname: <written>, ns: <uri|nothing>, attrs: <ordered record> }`
- **`end` event:** `{ kind: "end", depth: <long>, line: <long>, name: <local>, qname: <written>, ns: <uri|nothing>, attrs: {} }`
- **`text` event:** `{ kind: "text", depth: <long>, line: <long>, text: <string> }`

## 4. Precision, Date & Quirk Notes

- **`end` event line number (`examples/xml_reader_test.bas:11-14`, `src/modules/xml.c:1154-1157`):** An `end` event reports the line number on which the **element started** (matching libxml2's `xmlGetLineNo(xmlTextReaderCurrentNode(r))`), NOT the line of its closing tag. Thus `end book` for `b1` reports `line=2` (even though `</book>` is on line 4), `end book` for `b2` reports `line=5`, and `end catalog` reports `line=1`.
- **Depth numbering:** Root `<catalog>` is at `depth=0`; `<book>` at `depth=1`; `<title>` at `depth=2`; text `"XML"` inside `<title>` at `depth=3`; matching `end` events have the same depth as their opening `element` event.
- **Whitespace skipping:** Whitespace-only text nodes between elements (indentation + newlines) are skipped by `xml.read` (`src/modules/xml.c:1311-1317`).
- **Idempotent `xml.close`:** Calling `xml.close(r)` a second time is a no-op (`src/modules/xml.c:1339-1345`). Calling `xml.read(r)` after close raises `xml.read on a closed reader`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMLREAD-R01` | `examples/xml_reader_test.bas:15-23` | Program start | Build `src`; if `examples/tmp_xml_reader.xml` exists, delete it; write `src` to `examples/tmp_xml_reader.xml` | Temp file created on disk |
| `XMLREAD-R02` | `examples/xml_reader_test.bas:25-31` | Open `xml.reader("examples/tmp_xml_reader.xml")` and loop `xml.read(r)` | Break loop when `is_nothing(ev)` (EOF) | None directly |
| `XMLREAD-R03` | `examples/xml_reader_test.bas:32-34` | `ev["kind"] = "text"` | Increment `n`; format `text [<text>] depth=<d> line=<l>` | `text [XML] depth=3 line=3`, `text [Streaming] depth=3 line=6` |
| `XMLREAD-R04` | `examples/xml_reader_test.bas:35-43` | `ev["kind"] != "text"` (`"element"` or `"end"`) | Increment `n`; if `kind = "element"` and `has(ev["attrs"], "id")`, set `attrnote = " id=" + ev["attrs"]["id"]`, else `""`; print `<kind> <name><attrnote> depth=<d> line=<l>` | 10 `element`/`end` lines |
| `XMLREAD-R05` | `examples/xml_reader_test.bas:45` | After reader loop exits | Print total event count (`n = 12`) | `total_events=12` |
| `XMLREAD-R06` | `examples/xml_reader_test.bas:48-50` | Call `xml.close(r)` twice | Second close succeeds as no-op | `double_close_ok=true` |
| `XMLREAD-R07` | `examples/xml_reader_test.bas:52-53` | Program cleanup | Delete `examples/tmp_xml_reader.xml` | Temp file removed |

## 6. External Calls & Error Propagation

- `xml.reader(path)`, `xml.read(r)`, `xml.close(r)`: no `on error` trap; errors propagate.
- File builtins: `exists`, `write`, `delete`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMLREAD-V01` | `R01-R07` | Normal run with no pre-existing temp file | Exact match with `examples/xml_reader_test.out`; `examples/tmp_xml_reader.xml` does not exist after run |
| `XMLREAD-V02` | `R01` | Pre-existing `examples/tmp_xml_reader.xml` before run | File is deleted and overwritten, then cleaned up after run; output unchanged |
| `XMLREAD-V03` | `R06` | Calling `xml.read(r)` after `xml.close(r)` (unit test on `GbXmlReader`) | Raises `GbXmlException` (`xml.read on a closed reader`) |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None.
- **Risks:** Standard Java StAX `XMLStreamReader.getLocation().getLineNumber()` reports the closing tag's line on `END_ELEMENT`, NOT the start tag's line. `GbXmlReader` must maintain a stack of open elements' start-tag line numbers so `end` events report the exact start-tag line per `examples/xml_reader_test.bas:11-14`.
