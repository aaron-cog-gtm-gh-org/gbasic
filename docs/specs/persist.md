# persist — wave 0

## Identity, entry contract and file layout

Source: `stdlib/persist.bas:4-32`; filesystem-backed application state, exercised by `examples/persist_store_test.bas`. No loads or globals. All path strings and payloads are read-only. Exports: `ensure_dir(path)`, `write_atomic(path, record)` (payload need not be a record), `write_text_atomic(path,text)`, and `read_status(path)`. Writes return nothing. Read status fields are ordered `status,value,message`. No version field is required or interpreted. Storage is UTF-8 strict JSON, or raw text for the text writer, without an added newline. Scratch is exactly the destination spelling plus `.tmp`.

## Exact rules and external errors

| Rule | Source | Trigger, operation and outcome |
|---|---|---|
| P1 | stdlib/persist.bas:43-46 | Call make_dir with parents:true. Existing directories are accepted; failures propagate. Return nothing. |
| P2 | stdlib/persist.bas:51-59 | Before touching a file, refuse unencodable values with `persist: value is not JSON-encodable for <path>`. JSON permits nested arrays, ordered records, booleans/text/finite numbers and nothing (emitted as null); not unknown, money, time or file values. The encoding preflight bounds recursion at 256 (src/eval.c:20481-20506). |
| P3 | stdlib/persist.bas:57-76 | Write/truncate the scratch; rename over destination atomically. No non-atomic fallback, automatic parent creation or scratch cleanup on failure. Rename failure keeps the scratch and the old destination; atomic visibility is not an fsync durability guarantee (src/eval.c:14870-14899). Raw text skips JSON entirely. |
| P4 | stdlib/persist.bas:101-106 | An interior NUL raises when creating the file reference, before the error handler. If exists is false (follows links), return missing, nothing, empty message. |
| P5 | stdlib/persist.bas:122-128 | Catch and clear read error, return corrupt, nothing and the read diagnostic. A directory that exists follows this branch. |
| P6 | stdlib/persist.bas:129-135 | Parse once using try_decode, not strict json_decode. Loaded includes any parsed value, including a scalar, nothing or unknown. Parser refusal yields corrupt/nothing plus `<reason> at byte <offset> (line <line>, column <column>)`; byte is zero-based, line and byte-column one-based (src/eval.c:23321-23326,23933-23948). Keep original data untouched. |
| P7 | src/eval.c:23328-23470,23586-23873 | The lenient decoder accepts whitespace, quoted object keys only, standard escapes, raw non-NUL controls in strings, no trailing commas, no duplicate keys, nothing/unknown, signed decimal and hex numbers and nonfinite dialect tokens. Exact numeric tags follow decoder lexical conversion, not a double round-trip. UTF-8 BOM is skipped and warns 2132 (src/eval.c:13452-13461,23960-23992). |

## Test vectors

| Vector | Rules | Input | Expected outcome |
|---|---|---|---|
| P-A | P1,P3,P4,P6 | Missing nested path, ensure parent twice, write a mixed ordered record twice | Missing then loaded; replacement bytes match JSON; scratch absent. |
| P-B | P2,P3 | Unknown/money/nan payloads; raw text; existing directory as target | Invalid JSON rejected before write; raw bytes unchanged; rename refusal leaves scratch and directory. |
| P-C | P4–P7 | Absent file, directory, empty, malformed, duplicate, CR/LF/UTF-8, bare dialect tokens, strict JSON | Exact status and positions; source bytes untouched. Existing oracle: `tests/persist/{status,dialect,roundtrip}.out`. |

Cross-device rename requires a separately mounted destination for a direct OS-level test. Native errno wording is platform-specific.
