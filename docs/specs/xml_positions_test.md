# Program Deep Specification: `examples/xml_positions_test.bas`

## 1. Identity & Role

- **Program name:** `xml_positions_test`
- **Source path:** `examples/xml_positions_test.bas`
- **Golden oracle:** `examples/xml_positions_test.out` (44 lines, UTF-8, LF)
- **Migration wave / batch:** Wave 0 / `wave-0-30-xml`
- **Target Java class:** `org.gbasic.migration.examples.XmlPositionsTest`
- **Domain:** Opt-in XML source positions (`{ positions: true }`), 16-bit line-clamp avoidance (>65535 lines), options record validation, streaming reader node line numbers, UTF-8 byte ranges (`byte_start`, `byte_end`, `content_start`, `content_end`, `attribute_bytes`) vs Unicode codepoint `mid(...)`, and exact 64-bit integer arithmetic on position fields.
- **Callers:** Standalone top-level script (no `program main` wrapper).
- **Callees / modules:** Native module `xml` (`xml.parse`, `xml.find`, `xml.find_all`, `xml.reader`, `xml.read`, `xml.close`); builtins `read`, `print`, `encode`, `keys`, `string`, `len`, `chr`, `is_nothing`, `contains`, `append`, `type`, `byte_slice`, `byte_count`, `mid`, `has`; error trapping `on error goto next`, `error`, `error.message`, `error.clear()`.

## 2. Entry Contract

- **Entry point:** Top-level statements (`examples/xml_positions_test.bas:13-124`), mapped to `main(String[] args)`.
- **Parameters:** None read.
- **Globals / environment:** Expects current working directory (or resolved repo root) to contain `examples/fixtures/xml/hard_cases.xml`.
- **Exit behavior:** Normal exit (status 0) after writing 44 LF-terminated UTF-8 lines to stdout.

## 3. Files, Keys & Record Layouts

### Input files
- `examples/fixtures/xml/hard_cases.xml` (read via `read(src)` at line 16 and streamed via `xml.reader(rsrc)` at line 63): 14-line UTF-8 XML fixture containing leading/interior comments, mixed content, entities, CDATA, `<empty/>`, `<spaced>`, `<ns:qualified>`, `<nested>`, `<utf8>héllo — 日本語</utf8>` (540 codepoints, 549 UTF-8 bytes), and two `<dup>` elements on line 13.

### Record layouts
- **Default `xml.parse` node keys (exact insertion order):** `["name","qname","ns","attrs","children"]`.
- **With `{ positions: true }` keys (exact insertion order):** `["name","qname","ns","attrs","children","line","byte_start","byte_end","content_start","content_end","attribute_bytes"]`.
- **`attribute_bytes` record:** maps each attribute name as written in the start tag (including `xmlns:...` if present) to `{ byte_start: <exact long>, byte_end: <exact long> }` covering the raw bytes inside the attribute quotes (entities not decoded).
- **Reader event record:** `{ kind, depth, line, name, qname, ns, attrs }` (for `element`/`end`) or `{ kind, depth, line, text }` (for `text`).

## 4. Precision, Date & Quirk Notes

- **No 16-bit line clamp (and libxml2 `XML_PARSE_BIG_LINES` +1 quirk at >=65535):** Line numbers must use 32-bit/64-bit integers (`long`), never clamping at 65535. Measured against `libxml2.so.2`, `XML_PARSE_BIG_LINES` uses `65535` as a sentinel in `xmlNode.line` and stores a 1-based offset in `psvi`, causing lines `>= 65535` to report `true_line + 1` (`examples/xml_positions_test.bas:36-46` puts the 70,000th `<r/>` on physical line 70002, and `examples/xml_positions_test.out:12` records `last line 70003 (clamped would be 65535)`). `GbXml.libxml2Line` preserves this exact quirk for golden parity.
- **UTF-8 bytes vs Unicode codepoints:**
  - `len(text)` returns Unicode codepoint count (`540` for `hard_cases.xml`).
  - `byte_count(text)` returns UTF-8 byte count (`549` for `hard_cases.xml`).
  - `byte_slice(text, start, length)` slices `length` UTF-8 bytes starting at 0-based byte offset `start` and decodes as UTF-8.
  - `mid(text, start, length)` slices `length` Unicode codepoints starting at 0-based codepoint offset `start` (gBASIC `mid` is 0-based codepoint-indexed; passing byte offsets `u.byte_start` and `u.byte_end - u.byte_start` deliberately produces the shifted multi-line slice `<utf8>héllo — 日本語</utf8>\n  <dup>o` in lines 33-34 of `.out`).
- **Exact 64-bit integers (book gap G39):** `line`, `byte_start`, `byte_end`, `content_start`, `content_end`, and `attribute_bytes.<attr>.byte_start/byte_end` are exact integers (`GbNumber.integer(long)`). Adding `9007199254740992` (`2^53`) to `v.line` (`1`) yields `9007199254740993`, and adding `9007199254740991` to `ln.byte_start` (`24`) yields `9007199254741015` without double-precision rounding loss.
- **`>` inside attribute values:** Tag-end scanning must respect single/double quotes so `<inv no="A>7" cur='USD'>` does not terminate the start tag at the `>` inside `"A>7"`.
- **Self-closing element content range:** For `<empty/>`, `content_start == byte_end` and `content_end == byte_end`.
- **`encode(keys(rec))`:** Serializes the key list as compact JSON array of quoted strings (`["name","qname",...]`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMLPOS-R01` | `examples/xml_positions_test.bas:13-20` | Read `hard_cases.xml`, parse default and with `{ positions: true }` | Default node has 5 keys; positioned node has 11 keys in exact order | `default keys:   ["name","qname","ns","attrs","children"]`, `with positions: ["name","qname","ns","attrs","children","line","byte_start","byte_end","content_start","content_end","attribute_bytes"]` |
| `XMLPOS-R02` | `examples/xml_positions_test.bas:22-28` | Query `.line` on `p`, `xml.find(p, "empty")`, and `xml.find_all(p, "dup")` | `p.line = 3`, `empty.line = 8` (comment on line 7), `d[0].line = 13`, `d[1].line = 13` | `root line 3`, `empty line 8`, `dup lines 13 13` |
| `XMLPOS-R03` | `examples/xml_positions_test.bas:30-33` | Parse `<p> <x/> </p>` with `true`, `{ keep_space: true }`, and default | Boolean `true` -> 3 children; record `{ keep_space: true }` -> 3 children; default -> 1 child | `--- keep_space, both spellings ---`, `boolean 3`, `record  3`, `default 1` |
| `XMLPOS-R04` | `examples/xml_positions_test.bas:35-46` | Build XML with header + `<root>` + 70,000 `  <r/>\n` + `</root>` and parse with `{ positions: true }` | `len(b.children) = 70000`; last child `line = 70003` (not clamped at 65535) | `--- past the 16-bit clamp ---`, `elements 70000`, `last line 70003 (clamped would be 65535)` |
| `XMLPOS-R05` | `examples/xml_positions_test.bas:48-54` | Enable `on error goto next`; call `xml.parse(text, { positionz: true })` | Unknown option raises error `xml.parse: unknown option 'positionz' (known: keep_space, positions)`; `if error` prints message and calls `error.clear()` | `--- an unknown option is refused by name ---`, `refused: xml.parse: unknown option 'positionz' (known: keep_space, positions)` |
| `XMLPOS-R06` | `examples/xml_positions_test.bas:56-79` | Open `xml.reader(rsrc)` on `hard_cases.xml`, loop `xml.read(rd)` until `is_nothing(ev)`, filter `ev.kind = "element"` | Collect space-prefixed `names`, `lines`, and deduplicated `distinct` line list (`contains`/`append`); close reader | `--- the streaming reader reports the NODE's line, not the buffer's ---`, `elements root mixed b i entities cdata empty spaced qualified nested a b c utf8 dup dup`, `lines    3 4 4 4 5 6 8 9 10 11 11 11 11 12 13 13`, `distinct lines 10` |
| `XMLPOS-R07` | `examples/xml_positions_test.bas:81-90` | Parse `text` with `{ positions: true }`; iterate `rr.children`; filter `type(c) = "record"` | Slice each child element's exact UTF-8 byte span `[c.byte_start, c.byte_end)` from `text` via `byte_slice` | `--- byte ranges extract the element's own source ---` + 10 element source slices |
| `XMLPOS-R08` | `examples/xml_positions_test.bas:92-102` | `u = xml.find(rr, "utf8")`; compare `len(text)` vs `byte_count(text)` and `byte_slice` vs `mid` | `len(text) = 540`, `byte_count(text) = 549`; `byte_slice` extracts exact `<utf8>...</utf8>`, while `mid` (codepoint-indexed) shifts into `<dup>o` | `--- the range is BYTES, and \`mid\` is codepoints ---`, `  codepoints 540 bytes 549`, `  byte_slice [...]`, `  mid        [...]` (2 lines) |
| `XMLPOS-R09` | `examples/xml_positions_test.bas:104-106` | Parse `text` without options; check `has(plain, "byte_start")` | `byte_start` absent -> `false` | `--- ranges are absent unless asked for ---`, `  has byte_start: false` |
| `XMLPOS-R10` | `examples/xml_positions_test.bas:108-124` | Parse `<inv no="A>7" cur='USD'><line qty="3">Bolt &amp; nut</line><empty/></inv>` with `{ positions: true }` | Extract `content_start..content_end` for `v` and `ln`, `attribute_bytes` for `no`, `cur`, `qty`; verify `em.content_start == em.byte_end && em.content_end == em.byte_end`; compute exact `v.line + 9007199254740992` and `ln.byte_start + 9007199254740991` | `--- content and attribute ranges, exact (book gap G39) ---` + 7 lines ending with `  exact: 9007199254740993 9007199254741015` |

## 6. External Calls & Error Propagation

- `xml.parse(text, opts)`: raises `GbXmlException` (`xml.parse: unknown option '<k>' (known: keep_space, positions)`) on unknown record keys; caught via `on error goto next` at lines 49-54.
- `xml.find(node, path)` / `xml.find_all(node, path)`: pure tree navigation over local names.
- `xml.reader(path)` / `xml.read(rd)` / `xml.close(rd)`: streaming pull reader over `hard_cases.xml`.
- Builtins: `read`, `encode`, `keys`, `len`, `byte_count`, `byte_slice`, `mid`, `has`, `type`, `contains`, `append`, `chr`, `string`, `is_nothing`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMLPOS-V01` | `R01-R10` | `examples/fixtures/xml/hard_cases.xml` | Byte-for-byte match with `examples/xml_positions_test.out` |
| `XMLPOS-V02` | `R04` | Generated 70,000-element document | `last.line == 70003` (> 65535) |
| `XMLPOS-V03` | `R05` | Unknown option `{ positionz: true }` | Throws `GbXmlException` with exact message `xml.parse: unknown option 'positionz' (known: keep_space, positions)` |
| `XMLPOS-V04` | `R07, R08, R10` | UTF-8 multi-byte content + `>` inside attribute quotes + self-closing element | `byte_slice` exact; `mid` shifted; `no` is `A>7`; `em.content_start == em.byte_end`; exact 64-bit sums `9007199254740993` and `9007199254741015` |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None.
- **Risks:** In `xml_positions_test.bas:38-41`, constructing a 70,000-line string in a loop in Java should use `StringBuilder` to avoid O(n^2) concatenation overhead while producing the exact same XML string. Also, `byte_slice` and `mid` must match gBASIC's exact 0-based UTF-8 byte vs Unicode codepoint semantics (`codePointCount` / `offsetByCodePoints`).
