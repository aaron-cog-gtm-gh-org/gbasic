# Finio — financial file adapter framework

`stdlib/finio.bas` is a caller-owned registry and byte-oriented framework,
not a bank format implementation. No global registry or startup effects.
Only read_file, write_file and scan touch storage; all other inputs and outputs
are explicit. Recognizer, reader, validator, writer and write classifier are
adapter callbacks. No callbacks are supplied by this library.

| Source lines | Operation and contract |
|---|---|
| 52–169 | `open_text(text, options)`: allowed format, revision (both required), origin (empty), framing (lines), record_length (0), record_terminator (empty). Preserve original byte sequence; return records, absolute byte offsets, observed terminators and options. Fixed requires positive length and allows a short last record. Lines split at LF, peel an immediately preceding CR into terminator; include blank records, never add a record after final LF. Terminated requires a one-byte terminator; pick earlier of terminator and LF; skip only leading space/tab/CR and empty resulting records. Unknown framing raises. source_text returns original unchanged. |
| 177–266 | Layout is a nonempty array of concept, offset, length; reject extra/missing fields, duplicate concept, negative offset or nonpositive length. Render refuses unknown concepts and missing, nontext or wrong-byte-width values. Allocate max(offset + length) spaces; overlay in layout order with later overlaps winning. Concepts returns declaration order. |
| 288–378 | Location variants fixed_width (record, byte_offset, byte_length), delimited (row, column), spreadsheet (sheet, row, column; optional cell), xml (path, occurrence; optional line, byte_offset, byte_length), json (json_pointer). Extra/missing fields rejected. Describe fixed range uses inclusive end offset+length−1; spreadsheet prefers sheet!cell; XML includes occurrence and optional line. |
| 384–458 | Resolve concept then check record index; extract byte slice, report absolute offset + relative field offset and declared length, format and revision. semantic_value requires nonempty sources array and transformations array; carries caller's value unchanged. read_field trims raw; empty returns unknown before validating kind, text returns trimmed text, digits accepts ASCII 48–57 exclusively or returns invalid with zero-based trimmed byte index and unsigned byte, then calls number(). Other kinds raise. |
| 473–659 | Five registry states discovered/spec_obtained/researched/implemented/verified; six acquisition classes OPEN/CONTROLLED/PUBLIC_VENDOR/DE_FACTO/HUMAN_REQUIRED/INSUFFICIENT. Require id, state, acquisition class. Evidence sources require recognized source_type, reference, retrieval date; all post-discovery states require at least one. Optional priority active/periodic/dormant. Validate vectors individually with name, reference, date, usage and redistribution; use prohibited is excluded, permitted redistribution requires permitted use. Blocked acquisition requires nonempty blocked_by; implemented/verified require implementation_allowed true. |
| 664–739 | adapter_rule requires behavior, rule, evidence, spec_revision, authority, retrieved. Adapter requires id, nonempty revisions, callable recognise/read, registry_entry and Boolean byte_fidelity; validate registry metadata before returning. Registry preserves declared order and rejects duplicate id; find_adapter refuses missing id and lists known ids. |
| 749–798 | identify calls every recognizer, refuses vocabulary outside exact/strong/possible/ambiguous/unknown; excludes unknown. Return unknown for zero, lone claim verbatim for one, ambiguous for several regardless of ordering/strength; preserve reasons, revision and framing defaults. |
| 804–908 | read_text accepts adapter/revision/asof/framing/record_length/record_terminator/origin. Pin bypasses identify; call pin's recognizer only if framing absent (for framing only). Automatic unknown/ambiguous raises, otherwise append reasons and inherit recognized revision unless pinned. Default first adapter revision with explanation; refuse unsupported revision before reading. asof is accepted but unused. Open source and call read; body defaults records/loss to arrays and entities to record. read_file injects path as origin only when not supplied. |
| 915–951 | validate identifies adapter by document id; requires callback and array of issues. Each issue requires code, severity, message; accepts record/concept/expected/found; severity exact error/warning/note. Callback errors propagate. |
| 963–1029 | classify_write defaults representable without callback; vocabulary representable/lossy/impossible. write_text checks writer exists first; impossible always raises, lossy needs explicit true, then invoke writer and require text. Return text/loss/classification/adapter/revision/byte_fidelity. write_file runs this guard before writing bytes. |
| 1036–1107 | Loss is uninterpreted, unrepresentable or narrowed; why required, other named details default unknown. Coverage counts per byte clipped at record length; report grouped contiguous zero-count gaps and >1 overlaps, complete iff neither. |
| 1117–1205 | Scan enumerates file paths in filesystem builtin order; catches read failures per file into unreadable (with why), not recognizer errors; separates unknown/ambiguous and counts recognized by adapter or adapter/revision. _options requires record and approved keys; _required checks key presence, not truthiness. |

## Test seeds

Mixed UTF-8/ASCII terms and short last fixed record prove byte offsets, not
codepoints. Terminated input with padded and empty records proves offsets and
skipping. Render multibyte wrong width and overlapping fields; read blank,
digits and invalid UTF-8 lead byte. Two exact claims must be ambiguous; pin
with a supplied framing must not call recognizer. Lossy writer must not run
before opt-in; impossible must never run. Missing validator is never an
empty issue list. Use synthetic vectors only; no real payment records. The
library has no paired stdout golden; the source test driver is
`tests/run_finio.sh`.
