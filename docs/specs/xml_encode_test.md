# xml_encode_test — XML tree encoding

## 1. Identity & Role

Wave 0, batch `wave-0-29-xml`. Source: `examples/xml_encode_test.bas`.
Target: `org.gbasic.migration.examples.XmlEncodeTest`. The example suite
invokes this CLI example to characterize XML encoding and structural
round-tripping. The program imports the native `xml` module and calls its
own `roundtrips(s)` function. Stdout oracle: `examples/xml_encode_test.out`.

## 2. Entry Contract

`program main(args)` receives the CLI argument array but never reads or
mutates it (`examples/xml_encode_test.bas:9-40`). The internal function
takes one XML string by value and returns a boolean (lines 4–7). No stdin,
persistent globals, return values from main, or file writes. Normal execution
prints 13 lines and exits successfully; no program error handler is installed.

## 3. Files, Keys & Record Layouts

All inputs are inline strings or in-memory records. No files, channels,
keyed storage, or locks. A default parsed element has ordered fields
`name` (local string), `qname` (qualified string), `ns` (URI string or
`nothing`), `attrs` (ordered record, namespace declarations before ordinary
attributes, keys as written), and `children` (ordered element records and
text strings). The hand-built record at `examples/xml_encode_test.bas:22-27`
has only `name = "x"`, `attrs = {n: 5, s: "a<b&c"}`, and
`children = ["hello & <world>"]`; `n` precedes `s`.

## 4. Precision, Date & Quirk Notes

No rounding, date, or indexing rules. The exact integer `5` is converted to
attribute text, not used in arithmetic. Text escapes `&`, `<`, and `>`;
attributes additionally escape double quotes and are delimited by double
quotes. A string `qname` takes precedence over `name`; otherwise the latter
is used. Compact output has no XML declaration or inserted indentation.
Empty children encode as `<e/>`. Pretty output indents element children two
spaces; text-only child elements remain on one line. The helper compares
serialized node structure, **not** original versus rewritten XML text
(`examples/xml_encode_test.bas:4-7`; `src/modules/xml.c:982-1090`).

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| ENC-R01 | `examples/xml_encode_test.bas:4-7,9-10` | Entry; each helper call | Load `xml`; helper parses `s` as `once`, compact-encodes it, reparses that string, and compares both serializations | Helper returns `true` on equality, `false` otherwise; no direct print |
| ENC-R02 | `examples/xml_encode_test.bas:13-14` | Entry | Parse order A1 with Widget then Gadget; encode compactly | Golden line 1, prefixed `encode ` |
| ENC-R03 | `examples/xml_encode_test.bas:17-18` | Entry | Decode text/attribute entities during parse, then escape again by context during encoding | Golden line 2, prefixed `escaped ` |
| ENC-R04 | `examples/xml_encode_test.bas:22-28` | Entry | Construct hand-built record above; stringify integer attribute and escape attribute/text characters | Golden line 3, prefixed `handbuilt ` |
| ENC-R05 | `examples/xml_encode_test.bas:31-35` | Each inline XML literal | Call the helper for nested/attributed, prefixed namespace, default namespace, empty, then entity-containing trees | In that order: `rt_attrs_nested true`, `rt_prefix_ns true`, `rt_default_ns true`, `rt_empty true`, `rt_entities true` |
| ENC-R06 | `examples/xml_encode_test.bas:38-40` | Entry after comparisons | Print heading and pretty-encode the original order tree | `--- pretty ---`, then golden lines 10–13 |

## 6. External Calls & Error Propagation

Native calls are `xml.parse` (strict, default options) and `xml.encode`
(compact by default; explicitly pretty at line 39). Builtins are `serialize`
for the structural oracle, `string` for lowercase boolean text, and
`print`. All errors are unhandled in this program; a helper parse or encode
failure propagates instead of yielding `false`. No external program or
service is invoked.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded records | Expected outputs & mutations |
|---|---|---|---|
| ENC-V01 | ENC-R01–R06 | Run with no args and the source literals | Exact `examples/xml_encode_test.out`; no file changes |
| ENC-V02 | ENC-R01, R05 | Direct helper inputs `<e/>`, `<p:r xmlns:p='urn:x'><p:v>1</p:v></p:r>`, `<r xmlns='urn:d'><v>1</v></r>` | Return `true` for each; parsed empty children are empty and namespace URI/prefix survive; no direct stdout |
| ENC-V03 | ENC-R03, R04 | Line 17 literal and lines 22–27 record | Encoded content matches golden lines 2–3 after removing their label prefixes; integer attribute is `n="5"` |
| ENC-V04 | ENC-R02, R06 | Line 13 order document, compact and pretty | Golden line 1 after its prefix, and golden lines 10–13 (two-space indent, no inserted split inside item text) |
| ENC-V05 | ENC-R01 | Invalid helper input `<e>` (supplemental) | Strict parse fails before comparison; no boolean result, no direct stdout |

## 8. Open Questions, Dead Code & Risks

The five literals all yield equality; no false comparison is exercised by
this program. Comments at lines 1–2, 12, 16, 20–21, 30, and 37 are
non-executable. Do not implement a Java serialization format for this
example just to compare bytes: an ordered recursive comparison must retain
every parsed field and child value, not merely text or unordered attribute
map equality. The pretty output is printed, not fed into the helper.
