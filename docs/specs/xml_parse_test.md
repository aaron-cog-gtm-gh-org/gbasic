# Program Deep Specification: `examples/xml_parse_test.bas`

## 1. Identity & Role

- **Program name:** `xml_parse_test`
- **Source path:** `examples/xml_parse_test.bas`
- **Golden oracle:** `examples/xml_parse_test.out` (13 lines, UTF-8, LF)
- **Migration wave / batch:** Wave 0 / `wave-0-30-xml`
- **Target Java class:** `org.gbasic.migration.examples.XmlParseTest`
- **Domain:** XML in-memory parsing (`xml` module) — node records, attributes, nesting, namespaces, entity decoding, CDATA coalescing, whitespace drop/keep (including mixed content), and empty/un-namespaced elements.
- **Callers:** Standalone CLI entry point (`program main(args)`).
- **Callees / modules:** Native module `xml` (`xml.parse`, `node.encode()` -> `xml.encode`); builtins `print`, `string`, `count`, `is_nothing`.

## 2. Entry Contract

- **Entry point:** `program main(args)` (`examples/xml_parse_test.bas:3-38`).
- **Parameters:** `args` (CLI argument list; unread, read-only).
- **Globals / environment:** None. Pure in-memory execution; no filesystem I/O.
- **Exit behavior:** Normal exit (status 0) after writing 13 LF-terminated UTF-8 lines to stdout.

## 3. Files, Keys & Record Layouts

No files are opened. All data is constructed from inline XML string literals into gBASIC XML element records (`src/modules/xml.c:423-602`):

| Field | Type | Meaning |
| --- | --- | --- |
| `name` | `string` | Local element name (namespace prefix stripped) |
| `qname` | `string` | Qualified element name as written (`prefix:local` or `local`) |
| `ns` | `string` or `nothing` | Namespace URI in scope for the element, or `nothing` when un-namespaced |
| `attrs` | ordered `record` (`string -> string`) | Namespace declarations (`xmlns` / `xmlns:prefix`) followed by attributes keyed by qualified name as written, values entity-decoded |
| `children` | `array` of `record \| string` | Ordered child element records and coalesced text strings |

## 4. Precision, Date & Quirk Notes

- **Zero-based indexing:** `children[0]`, `children[1]` are 0-based (`examples/xml_parse_test.bas:10-11,16,21`).
- **Exact integer counts:** `count(...)` returns an exact integer (`string(count(...))` renders without `.0`).
- **Entity & CDATA coalescing:** The five predefined XML entities (`&lt;`, `&gt;`, `&amp;`, `&apos;`, `&quot;`) and numeric character references are decoded; CDATA sections are surfaced as text and adjacent text/CDATA runs are merged into a single string child (`src/modules/xml.c:31-35,522-533`).
- **Whitespace drop/keep rule (`src/modules/xml.c:488-559`):**
  - Default (`keep_space = false`): whitespace-only text runs between child elements are dropped ONLY when the parent element contains no non-whitespace direct text child (`keep_here = false`).
  - Mixed content (`<p>a <b>b</b> <i>c</i> d</p>`): because `<p>` has non-whitespace text children (`"a "`, `" d"`), `keep_here` becomes `true` for `<p>`, so the single space `" "` between `</b>` and `<i>` is preserved.
  - Nested indentation inside mixed content (`<p>a <q>  <x/>  </q> b</p>`): `keep_here` is evaluated per-element, not inherited; `<q>` has no non-whitespace text child so its `"  "` runs are still dropped.
  - Explicit `keep_space = true` (`xml.parse(text, true)`): all whitespace-only text runs are retained.
- **Method dispatch on XML node records:** `mixed.encode()` and `nest.encode()` invoke `xml.encode(node, false)` (compact serialization, self-closing `<x/>` when `children` is empty, `src/modules/xml.c:1042-1088`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMLPARSE-R01` | `examples/xml_parse_test.bas:3-4` | Program start | Load `xml` module | None |
| `XMLPARSE-R02` | `examples/xml_parse_test.bas:7-11` | Parse `<order id='A1' qty='3'><item>Widget</item><item>Gadget</item></order>` | Build root `order` with `attrs["id"]="A1"`, `attrs["qty"]="3"`, 2 child `item` elements whose `children[0]` are `"Widget"` and `"Gadget"` | `root order id=A1 qty=3`, `items 2`, `item0 Widget`, `item1 Gadget` |
| `XMLPARSE-R03` | `examples/xml_parse_test.bas:14-17` | Parse `<a:root xmlns:a='urn:example:x'><a:leaf>v</a:leaf></a:root>` | Strip prefix for `name` (`"root"`, `"leaf"`), preserve `qname` (`"a:root"`, `"a:leaf"`), populate `ns` (`"urn:example:x"`) | `ns local=root qname=a:root uri=urn:example:x`, `leaf local=leaf qname=a:leaf` |
| `XMLPARSE-R04` | `examples/xml_parse_test.bas:20-21` | Parse `<t>5 &lt; 10 &amp; 3 &gt; 1 <![CDATA[ raw <b> ]]></t>` | Decode `&lt;`, `&amp;`, `&gt;`; preserve CDATA literal `" raw <b> "`; coalesce adjacent text + CDATA into one string child `"5 < 10 & 3 > 1  raw <b> "` | `entity [5 < 10 & 3 > 1  raw <b> ]` |
| `XMLPARSE-R05` | `examples/xml_parse_test.bas:24-25` | Parse `<p> <x/> <y/> </p>` with default options and with `keep_space=true` | Default drops 3 whitespace-only runs -> 2 children; `keep_space=true` keeps all 3 -> 5 children | `ws_default 2`, `ws_keep 5` |
| `XMLPARSE-R06` | `examples/xml_parse_test.bas:28-29` | Parse mixed content `<p>a <b>b</b> <i>c</i> d</p>` and call `mixed.encode()` | `<p>` has non-whitespace text so inter-element `" "` is kept -> 5 children (`"a "`, `<b>`, `" "`, `<i>`, `" d"`); `encode()` reproduces `<p>a <b>b</b> <i>c</i> d</p>` | `ws_mixed 5 <p>a <b>b</b> <i>c</i> d</p>` |
| `XMLPARSE-R07` | `examples/xml_parse_test.bas:31-32` | Parse `<p>a <q>  <x/>  </q> b</p>` and call `nest.encode()` | `<p>` keeps its spaces, `<q>` drops its indentation whitespace, `<x/>` encodes self-closing | `ws_nested <p>a <q><x/></q> b</p>` |
| `XMLPARSE-R08` | `examples/xml_parse_test.bas:35-38` | Parse `<plain/>` | `plain["ns"]` is `nothing` (`is_nothing` -> `true`); `plain["children"]` has count `0` | `plain_ns_nothing true`, `plain_children 0` |

## 6. External Calls & Error Propagation

- `xml.parse(text)` / `xml.parse(text, true)`: no error handler is installed (`on error` not used); any parse error would terminate the program.
- `node.encode()`: delegates to `xml.encode(node, false)`.
- Builtins: `print`, `string`, `count`, `is_nothing`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMLPARSE-V01` | `R01-R08` | Empty `args`; inline XML literals | Exact byte-for-byte match with `examples/xml_parse_test.out` |
| `XMLPARSE-V02` | `R05-R07` | `<p> <x/> <y/> </p>` with `keep_space=false` vs `true`, mixed content `<p>a <b>b</b> <i>c</i> d</p>`, nested `<p>a <q>  <x/>  </q> b</p>` | Child counts 2, 5, 5; encoded strings match verbatim |
| `XMLPARSE-V03` | `R03, R08` | Prefixed namespace `<a:root xmlns:a='urn:example:x'>` vs un-namespaced `<plain/>` | `ns` is `"urn:example:x"` vs `GbPrint.Missing.NOTHING`; `attrs` retains `xmlns:a` |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None. Comments at lines 1-2, 6, 13, 19, 23, 26-27, 30, 34 are documentation only.
- **Risks:** Java's standard DOM/StAX parsers can split text/CDATA or collapse whitespace differently if not explicitly coalesced; the shared `GbXml` runtime must enforce gBASIC's exact per-element `keep_here` rule.
