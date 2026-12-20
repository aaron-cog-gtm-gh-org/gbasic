# Program Deep Specification: `examples/xml_refusals_test.bas`

## 1. Identity & Role

- **Program name:** `xml_refusals_test`
- **Source path:** `examples/xml_refusals_test.bas`
- **Golden oracle:** `examples/xml_refusals_test.out` (20 lines, UTF-8, LF)
- **Migration wave / batch:** Wave 0 / `wave-0-30-xml`
- **Target Java class:** `org.gbasic.migration.examples.XmlRefusalsTest`
- **Domain:** XML refusal boundaries and accepted neighbours — DTD-declared entities in text (refused across `xml.parse`, `xml.parse_file`, `xml.read`, `xml.subtree` to prevent silent text loss and XXE/billion-laughs), accepted predefined/char entities, unused DTD entities, DTD entity expansion in attributes, undeclared entity well-formedness error, and `xml.text` refusal on `unknown` (a `xml.find` miss) and non-element/non-string values.
- **Callers:** Standalone top-level script.
- **Callees / modules:** Native module `xml` (`xml.parse`, `xml.parse_file`, `xml.reader`, `xml.read`, `xml.skip_to`, `xml.subtree`, `xml.close`, `xml.find`, `xml.text`); builtins `print`, `chr`, `write`, `delete`, `is_unknown`, `string`; error trapping `on error goto next`, `error`, `error.message`, `error.clear()`.

## 2. Entry Contract

- **Entry point:** Top-level statements (`examples/xml_refusals_test.bas:11-80`), mapped to `main(String[] args)`.
- **Parameters:** None read.
- **Side effects:** Creates `examples/tmp_xml_refusals.xml` at line 35, reads it via `xml.parse_file` and two `xml.reader` passes, and deletes it at line 59.
- **Exit behavior:** Normal exit (status 0) after writing 20 LF-terminated UTF-8 lines to stdout.

## 3. Files, Keys & Record Layouts

### Temp file
- `examples/tmp_xml_refusals.xml`:
  ```xml
  <!DOCTYPE a [<!ENTITY y 'Y'>]>
  <a><b>ok</b><c>&y;</c></a>
  ```
- Deleted at `examples/xml_refusals_test.bas:59`.

### Refusal message contracts (exact strings verified against `examples/xml_refusals_test.out` and `src/modules/xml.c`)
1. **DTD-declared entity in text (`xml.parse`, `xml.parse_file`, `xml.subtree`):**
   `xml: line <L> uses the entity &<name>; in text, which the document's DTD declares, and xml expands no DTD entity in text (that is how XXE and billion-laughs attacks work), so its text would be lost; write the text in place of the entity`
2. **DTD-declared entity in text (`xml.read`):**
   `xml.read: line <L> uses the entity &<name>; in text, which the document's DTD declares, and xml expands no DTD entity in text, so its text would be lost; write the text in place of the entity`
   *(Matches `src/modules/xml.c:1299-1301` and `examples/xml_refusals_test.out:10` — note `xml.read:` omits the `(that is how XXE and billion-laughs attacks work)` parenthetical present in `xml:`.)*
3. **Undeclared entity in text (`<a>&q;</a>`):**
   `xml: Entity 'q' not defined (line 1, column 7)`
4. **`xml.text(unknown)`:**
   `xml.text was given unknown, which is what xml.find answers when nothing matched (a path is a chain of child names from the element it starts at); check the find with is_unknown first if a miss is expected`
5. **`xml.text(<number>)`:**
   `xml.text expects an element or a text child, not number`

## 4. Precision, Date & Quirk Notes

- **`on error goto next`:** Installed once at line 13. When a statement raises a runtime error, `error` becomes truthy and `error.message` holds the raised string; execution continues on the next statement until `error.clear()` resets the error state.
- **Attribute vs text DTD entities:**
  - In **text** (`<a>&y;</a>`, `<b>x &y; z</b>`, `<c>&y;</c>`): DTD-declared entities are NOT expanded and MUST raise the refusal naming the entity and 1-based line number.
  - In **attributes** (`<a k='1&y;2'/>`): an internal DTD-declared entity IS expanded to `"1Y2"` (matching libxml2's `xmlNodeListGetString` on attribute children, `examples/xml_refusals_test.bas:27`). External entities / network fetches remain strictly forbidden (XXE-safe).
  - **Unused DTD entities** (`<!DOCTYPE a [<!ENTITY y 'Y'>]><a>plain</a>`): accepted; parses cleanly to `"plain"`.
  - **Predefined entities & char refs** (`&lt;&gt;&amp;&apos;&quot;&#65;&#x42;`): always expanded to `<>&'"AB`.
  - **Undeclared entity** (`<a>&q;</a>`): well-formedness error reporting entity name, line, and column (`xml: Entity 'q' not defined (line 1, column 7)`).
- **`xml.find` miss vs `xml.text`:** `xml.find` returns `unknown` (`GbPrint.Missing.UNKNOWN`) on miss. `xml.text(unknown)` refuses; `xml.text(nonElementNonString)` refuses naming the gBASIC type (`number`, `boolean`, `array`, `nothing`, etc.); `xml.text` on an element gathers descendant text recursively and trims leading/trailing ASCII whitespace (`isspace`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMLREF-R01` | `examples/xml_refusals_test.bas:11-13` | Program start | Load `xml`; enable `on error goto next` | None |
| `XMLREF-R02` | `examples/xml_refusals_test.bas:16-18` | `xml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a>&y;</a>")` | Refuses DTD entity `&y;` on line 1; print `error.message`; clear error | `declared entity in text: xml: line 1 uses the entity &y; in text, ...` |
| `XMLREF-R03` | `examples/xml_refusals_test.bas:19-21` | `xml.parse` with DTD entity `&y;` on line 3 between text `"x "` and `" z"` | Refuses DTD entity `&y;` on line 3; print `error.message`; clear error | `declared entity, line 3, between text: xml: line 3 uses the entity &y; in text, ...` |
| `XMLREF-R04` | `examples/xml_refusals_test.bas:23` | `xml.text(xml.parse("<a>&lt;&gt;&amp;&apos;&quot;&#65;&#x42;</a>"))` | Expands all 5 predefined entities + decimal `&#65;` (`A`) + hex `&#x42;` (`B`) | `[<>&'"AB]` |
| `XMLREF-R05` | `examples/xml_refusals_test.bas:25` | `xml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a>plain</a>").children[0]` | Unused DTD entity allowed; returns `"plain"` | `plain` |
| `XMLREF-R06` | `examples/xml_refusals_test.bas:27` | `xml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a k='1&y;2'/>").attrs.k` | Internal DTD entity in attribute value expands to `"1Y2"` | `1Y2` |
| `XMLREF-R07` | `examples/xml_refusals_test.bas:29-31` | `xml.parse("<a>&q;</a>")` | Undeclared entity raises well-formedness error at line 1, column 7; clear error | `undeclared entity: xml: Entity 'q' not defined (line 1, column 7)` |
| `XMLREF-R08` | `examples/xml_refusals_test.bas:33-38` | Write `tmp_xml_refusals.xml`; call `xml.parse_file(f)` | Refuses DTD entity `&y;` on line 2; clear error | `parse_file: xml: line 2 uses the entity &y; in text, ...` |
| `XMLREF-R09` | `examples/xml_refusals_test.bas:39-50` | Open `xml.reader(f)`: read 1 (`a`), read 2 (`b`), read 3 (`text "ok"`), read 4 (`end b`), read 5 (`c`), read 6 (`&y;`) | Reads 1-5 succeed; read 6 refuses `&y;` on line 2 with `xml.read:` prefix; clear error; close reader | `reader before it: a`, `reader text before it: ok`, `reader at it: xml.read: line 2 uses the entity &y; in text, ...` |
| `XMLREF-R10` | `examples/xml_refusals_test.bas:51-59` | Open `xml.reader(f)`: `skip_to("b")` + `subtree` (succeeds, text `"ok"`); `skip_to("c")` + `subtree` (refuses `&y;` on line 2); clear error; close reader; delete temp file | Subtree on `b` yields `"ok"`; subtree on `c` raises `xml: line 2 uses the entity &y;...`; temp file deleted | `subtree before it: ok`, `subtree holding it: xml: line 2 uses the entity &y; in text, ...` |
| `XMLREF-R11` | `examples/xml_refusals_test.bas:62-68` | Parse `<a><b><c>x</c></b><e></e></a>`; call `xml.text(xml.find(t, "c"))` (miss -> `unknown`) and `xml.text(5)` (number) | Both raise structured `xml` errors; print messages and clear | `text of a miss: xml.text was given unknown, ...`, `text of a number: xml.text expects an element or a text child, not number` |
| `XMLREF-R12` | `examples/xml_refusals_test.bas:71-74` | Call `xml.text` on `find(t, "b/c")`, `find(t, "e")`, `find(t, "b")`, and `find(t, "b/c").children[0]` | Returns `"x"`, `""`, `"x"`, `"x"` | `[x]`, `[]`, `[x]`, `[x]` |
| `XMLREF-R13` | `examples/xml_refusals_test.bas:76-80` | `n = xml.find(t, "c")`; `if is_unknown(n)` print confirmation; print `not error` | `is_unknown(n)` is `true`; `error` remains clear (`not error` -> `true`) | `a miss is decided before xml.text`, `no error after it: true` |

## 6. External Calls & Error Propagation

- Every expected refusal is caught by the `on error goto next` pattern (translated in Java via a small error-slot helper / `try { ... } catch (GbXmlException e) { ... }` preserving exact `error.message`, `error` boolean state, and `error.clear()`).
- Temp file `examples/tmp_xml_refusals.xml` is created and deleted within the run.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMLREF-V01` | `R01-R13` | Inline XML strings + transient `examples/tmp_xml_refusals.xml` | Exact byte-for-byte match with `examples/xml_refusals_test.out`; temp file deleted |
| `XMLREF-V02` | `R02, R03, R06` | Internal DTD entity in text vs attribute | Text raises refusal with line number; attribute expands `"1&y;2"` -> `"1Y2"` |
| `XMLREF-V03` | `R07` | Undeclared entity `<a>&q;</a>` | Raises `xml: Entity 'q' not defined (line 1, column 7)` |
| `XMLREF-V04` | `R11-R13` | `xml.text` on `unknown`, `GbNumber`, empty element, nested element, text string | Refuses `unknown` and `number`; returns `""` and `"x"` on valid nodes |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None.
- **Note on `xml:` vs `xml.read:` refusal wording:** `src/modules/xml.c:539-541` (`xml.parse`/`xml.parse_file`/`xml.subtree`) includes `(that is how XXE and billion-laughs attacks work)` whereas `src/modules/xml.c:1299-1301` (`xml.read`) omits that parenthetical, matching `examples/xml_refusals_test.out:1,2,7,10,12`.
- **Security risk:** Allowing internal DTD entity lookup for attributes must NEVER allow external entities (`SYSTEM`/`PUBLIC`), external DTDs, or recursive entity expansion (billion laughs). `GbXml` must cap/forbid external DTDs and recursive entity expansion in attributes.
