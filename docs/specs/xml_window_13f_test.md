# Program Deep Specification: `examples/xml_window_13f_test.bas`

## 1. Identity & Role

- **Program name:** `xml_window_13f_test`
- **Source path:** `examples/xml_window_13f_test.bas`
- **Golden oracle:** `examples/xml_window_13f_test.out` (5 lines, UTF-8, LF)
- **Migration wave / batch:** Wave 0 / `wave-0-30-xml`
- **Target Java class:** `org.gbasic.migration.examples.XmlWindow13FTest`
- **Domain:** Streaming XML windowing (`xml.reader` + `xml.skip_to` + `xml.subtree`) over a real SEC EDGAR Form 13F information table fixture (`examples/fixtures/edgar/f13_infotable_sample.xml`, 17 holdings in a default XML namespace).
- **Callers:** Standalone CLI entry point (`program main(args)`).
- **Callees / modules:** Native module `xml` (`xml.reader`, `xml.skip_to`, `xml.subtree`, `xml.find`, `xml.text`, `xml.close`); builtins `number`, `append`, `print`, `string`, `count`.

## 2. Entry Contract

- **Entry point:** `program main(args)` (`examples/xml_window_13f_test.bas:8-30`).
- **Parameters:** `args` (unread).
- **Globals / environment:** Reads `examples/fixtures/edgar/f13_infotable_sample.xml` relative to repository root.
- **Exit behavior:** Normal exit (status 0) after writing 5 LF-terminated UTF-8 lines to stdout.

## 3. Files, Keys & Record Layouts

### Input fixture
- `examples/fixtures/edgar/f13_infotable_sample.xml` (275 lines, UTF-8): root `<informationTable xmlns="http://www.sec.gov/edgar/document/thirteenf/informationtable">` containing 17 `<infoTable>` child elements. Row 17 contains `&amp;` (`Vanguard S&amp;P 500 Value ETF` -> `"Vanguard S&P 500 Value ETF"`).

### Row record layout
Each appended element of `rows`:
| Field | Type | Source path within `<infoTable>` |
| --- | --- | --- |
| `issuer` | `string` | `xml.text(xml.find(t, "nameOfIssuer"))` |
| `cusip` | `string` | `xml.text(xml.find(t, "cusip"))` |
| `value` | exact integer (`GbNumber`) | `number(xml.text(xml.find(t, "value")))` |
| `shares` | exact integer (`GbNumber`) | `number(xml.text(xml.find(t, "shrsOrPrnAmt/sshPrnamt")))` |

## 4. Precision, Date & Quirk Notes

- **Default-namespace local-name matching:** All elements in `f13_infotable_sample.xml` are in default namespace `http://www.sec.gov/edgar/document/thirteenf/informationtable`. `xml.skip_to(r, "infoTable")` and `xml.find(t, ...)` match by **local name** (`name`), ignoring namespace URI.
- **Adjacent-sibling cursor invariant (`src/modules/xml.c:1350-1393,1458-1465`):** `xml.subtree(r)` materializes the current start element and advances the reader cursor to the next node past the closing `</infoTable>`. `xml.skip_to(r, "infoTable")` checks the **current** node before advancing, so adjacent `<infoTable>` elements are never skipped over.
- **Exact integer summation:** `total` starts at `0` (`GbNumber.integer(0)`) and accumulates all 17 integer `value`s to `180807891`.
- **Entity decoding in subtree:** `Vanguard S&amp;P 500 Value ETF` decodes to `Vanguard S&P 500 Value ETF`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XML13F-R01` | `examples/xml_window_13f_test.bas:8-13` | Program start | Load `xml`; open `xml.reader("examples/fixtures/edgar/f13_infotable_sample.xml")`; initialize `rows = []`, `total = 0` | None |
| `XML13F-R02` | `examples/xml_window_13f_test.bas:14-22` | While `xml.skip_to(r, "infoTable")` returns `true` (17 iterations) | Materialize `t = xml.subtree(r)`; extract `issuer`, `cusip`, `value = number(...)`, `shares = number(...)` (nested path `shrsOrPrnAmt/sshPrnamt`); append row record to `rows`; `total = total + value` | `rows` has 17 records; `total = 180807891` |
| `XML13F-R03` | `examples/xml_window_13f_test.bas:23` | After `skip_to` returns `false` (EOF) | `xml.close(r)` | Reader closed |
| `XML13F-R04` | `examples/xml_window_13f_test.bas:25-26` | Print summary | `count(rows)` -> `17`; `total` -> `180807891` | `count=17`, `total_value=180807891` |
| `XML13F-R05` | `examples/xml_window_13f_test.bas:27-30` | Print spot-check rows at 0-based indices `0`, `4`, `16` | Format `row<1-based>: <issuer> \| <cusip> \| <value> \| <shares>` | `row1: Accenture Plc \| G1151C101 \| 3272150 \| 26295`, `row5: Berkshire Hathaway B \| 084670702 \| 56153766 \| 112220`, `row17: Vanguard S&P 500 Value ETF \| 921932703 \| 274670 \| 1253` |

## 6. External Calls & Error Propagation

- `xml.reader(path)`, `xml.skip_to(r, "infoTable")`, `xml.subtree(r)`, `xml.find(t, path)`, `xml.text(node)`, `xml.close(r)`: no `on error` trap; errors propagate.
- Builtins: `number`, `append`, `count`, `string`, `print`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XML13F-V01` | `R01-R05` | `examples/fixtures/edgar/f13_infotable_sample.xml` | Exact byte-for-byte match with `examples/xml_window_13f_test.out` |
| `XML13F-V02` | `R02` | Adjacent `<infoTable>` elements with no whitespace between `</infoTable><infoTable>` | Both elements yielded by `while xml.skip_to(r, "infoTable")` + `xml.subtree(r)` (verifying check-before-advance cursor invariant) |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None.
- **Risks:** Ensuring `xml.reader` resolves relative fixture paths cleanly when tests run from `java/` (with `gbasic.repo.root` set by Maven Surefire) as well as when run directly from the repo root.
