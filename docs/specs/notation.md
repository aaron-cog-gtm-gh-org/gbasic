# notation

## Identity and contract

Wave 0, batch `wave-0-16-stdlib-utilities`; the leaf library `stdlib/notation.bas:4-36`
is a hand-editable typed data format, not gBASIC source, JSON or the binary
serialization format. The native consumer/oracle is `tests/notation_test.bas:21-298`,
run by `tests/run_notation.sh:47-101`. No explicit library loads, file accesses,
globals, locking or print calls: a file/dir tag constructs only a typed path
(`src/eval.c:54020-54059`).

| Export | Read-only input | Return / refusal |
|---|---|---|
| `to_text` (`stdlib/notation.bas:593-618`) | One ordered record or zero-based array | String, with final LF; other roots and nested live values raise. |
| `from_text` (`stdlib/notation.bas:873-901`) | One string | Fresh record or array with typed values. A bad document raises; no partial result. |
| `try_from_text` (`stdlib/notation.bas:903-917`) | Same as `from_text` | Ordered `{ok, value, message}`: true/container/empty string or false/nothing/original message. |

No input mutation. Arrays preserve order; record keys keep insertion order,
including case, empty strings and embedded NUL. Duplicate assignments in the
parser replace the earlier value at its existing key position. Neither comments
nor original whitespace survive (`stdlib/notation.bas:30-35,383-423,448-454,844-857`).

## Representation and precision

Java uses ordered string-keyed maps, lists, string/boolean, distinct
`GbPrint.Missing` values, `GbNumber`, `Money`, `GbDateTime`, `GbDuration` and
distinct file/dir references. Source lexer positions count UTF-8 bytes; the
serializer's 72-character threshold uses code points
(`stdlib/notation.bas:375-380,418-484`; `src/eval.c:18582-18590`).
Numbers read through `number`: try exact int64 and bounded decimal before
binary64; leading-space, exponent, hex and nonfinite C spellings are handled
by the numeric conversion path where applicable (`src/eval.c:3306-3350,43305-43336`).
`string(v)` is deliberately the source's spelling, not a number tag: e.g.
`1.0` and `1e0` both serialize as `1`, so reading the serialization can
change the internal numeric kind. Guard digits on money are never rounded to
the display precision (`stdlib/notation.bas:180-199,225-226`).

## Rules

| ID | Source | Trigger, calculation and observable result |
|---|---|---|
| E1 | stdlib/notation.bas:47-109 | Iterate string bytes, wrap in double quotes: NUL uses backslash-u-brace-zero, quote/backslash escape themselves, LF/tab use n/t, other C0 controls and DEL use two uppercase hex digits between braces; copy remaining bytes. Identifier byte is A–Z, a–z, underscore, or a decimal digit after the first byte. |
| E2 | stdlib/notation.bas:114-127 | Bare key only for a nonempty identifier; quote everything else, including Unicode and numeric keys. |
| E3 | stdlib/notation.bas:135-200 | Money tag is currency and payload is full-scale money text with trailing fractional zeros/dot stripped. Datetime display with colon but no hyphen uses time; otherwise exactly two colons uses datetime, otherwise date. Duration, file and dir use their type names; all these payloads use string rendering. Other kinds have no tag. |
| E4 | stdlib/notation.bas:204-248 | Indent by two spaces per depth. Untagged scalars render nothing, unknown, escaped string, lower-case boolean or number via string. Refuse the rest with type and display in the live-handle error. |
| E5 | stdlib/notation.bas:261-286 | Find a shared nonempty leaf tag recursively through arrays. An immediately nested empty list repeats the tag found so far: it is neutral after a match, but an empty list before the first match makes this scan fail. Untagged/different tags terminate the scan. |
| E6 | stdlib/notation.bas:295-325 | If there is no common tag, a list of at least two entirely tagged scalar items may use the most frequent tag; ties keep the first occurrence. Fewer than two hits never use a default. |
| E7 | stdlib/notation.bas:329-355 | For a nested array, emit an element-position default only when its own nonempty tag differs from the inherited tag; otherwise carry on. A record ignores the inherited tag. Tagged scalars emit just quoted text if tags match, or a brace tag, colon, space and quoted text if not; untagged scalars use E4. |
| E8 | stdlib/notation.bas:357-381 | Empty list is `[]`. Prefer own default to inherited, render elements at depth+1. Single-line form has one inner space on each side and comma-space separators; use it if no LF and its length plus 2*depth is at most 72. Otherwise break after opener, after each comma and before closer; use depth+1 for contents and depth for closer. |
| E9 | stdlib/notation.bas:383-424 | Empty record is `{}`. For each key in order, hoist an array default to its key, use a key-side tag for tagged scalar, no tag for a record/untagged scalar. Same inline versus multiline rule as E8. |
| E10 | stdlib/notation.bas:593-618 | Record at depth zero; array at depth zero with explicit root default if found. Append LF. All other roots raise with the type name. |
| L1 | stdlib/notation.bas:431-486 | Tokenize the entire string before parsing. Start at 1:1; LF advances line and resets column, space/tab/CR advance one; apostrophe discards to LF. Lex double quotes as STRING, braces/brackets/colon/comma as PUNCT, remaining text as L2; add a sentinel with the final position. |
| L2 | stdlib/notation.bas:488-518 | A word runs until ASCII space/tab/LF/CR, punctuation, quote or apostrophe. Leading digit or minus with another byte classifies it as NUMBER; other words can still be numeric when converted. No ordinary byte reaches the no-progress unexpected-character guard. |
| L3 | stdlib/notation.bas:523-565 | At closing quote return the accumulated bytes, raw bytes otherwise (even raw LF/NUL). Columns advance by the full byte count and raw LF inside quotes does not update the line. Backslash followed by n, t, quote or backslash decodes that byte; u calls L4. Unknown/terminal escape or missing quote raises at opening quote. |
| L4 | stdlib/notation.bas:567-591; src/eval.c:43839-43873 | Require opening brace, scan through closing brace, parse collected text with number after prefixing 0x. Failed conversion can escape without the notation location; zero is legal, and chr rejects fractional, out-of-range and surrogate codepoints. |
| P1 | stdlib/notation.bas:629-644 | A missing punctuation token reports expected token at its location; after list/record items report expected comma or closer. |
| P2 | stdlib/notation.bas:648-700 | Apply a tag and re-raise the modifier message with value token location after clearing/disarming the handler. Exact lower-case date/datetime/time/file/dir/duration names take precedence. Otherwise only uppercase-stable three-code-point tags use money.of, which checks a known active currency. Unknown tag reports its name. Context-dependent registered currencies must be supplied by the caller; the native ISO defaults are in `src/currency_table.h:19-198`. |
| P3 | src/eval.c:9049-9376,53435-53498,53691-53707,53780-53865,54020-54059 | Date infers precision from YYYY through YYYY-MM-DD HH:mm:ss (time separator space or T); datetime forces seconds. A full date with time can have Z/z or signed HH/HHMM/HH:MM offsets (subtract offset to UTC, keeping the read precision). Clock accepts HH, HH:mm, HH:mm:ss. Time/datetime truncate fractional seconds (period or comma) and warn 2123 if nonzero; date refuses them. Calendar/time component errors name their cause; malformed text names required ISO-like shape. Path tags reject interior NUL and never touch the filesystem. |
| P4 | stdlib/notation.bas:705-735; src/eval.c:9626-9637,49340-49356,49400-49443 | Trim then split on literal spaces, preserving internal empties. Consume complete count/unit pairs, ignore an unpaired final word. Convert count with number, units are singular/plural second/minute/hour/day only. Scale each pair (refuse fractional seconds beyond native relative tolerance), add and normalize fixed seconds into signed days/hours/minutes/seconds. Empty/no pairs gives zero. Encoder can render calendar components, but decoder refuses their units. |
| P5 | stdlib/notation.bas:738-760; src/eval.c:43305-43336 | Bare nothing/unknown/true/false match exactly; otherwise use number, including nonfinite spellings. The native conversion itself raises on invalid input rather than returning unknown, propagating its unlocated message. |
| P6 | stdlib/notation.bas:766-800 | Brace plus WORD and closing brace is element tag syntax and must have a colon; replace inherited tag, then recurse. Other braces parse a record, bracket parses an array with the inherited tag, string/word/number apply the current tag to token text if set; otherwise use string or P5. Anything else is expected value. |
| P7 | stdlib/notation.bas:802-831 | Empty array accepted; otherwise parse value followed by comma or close, carry tag through recursion. Immediate close after comma reports at the comma. |
| P8 | stdlib/notation.bas:832-871 | Empty record accepted; fields require WORD/STRING/NUMBER key, optional brace-delimited WORD tag, colon and value. Tag belongs only to this field. Preserve key spelling rather than parsing numeric names. Trailing comma reports at comma. |
| P9 | stdlib/notation.bas:874-901 | Empty token stream has a specific message. Plain root must open with brace or bracket; a tagged root must resolve to an array even if it resolves to a record. After successful root require END, otherwise report trailing content at first remaining token. |
| P10 | stdlib/notation.bas:908-917 | Catch decode errors and preserve only message; nothing value on error. |

## External calls and error propagation

The only delegated behavior is runtime value/collection/string operations, chr,
number, money.currency/text/of and the five modifiers cited above. Money text
allows a sign, decimal point and exponent; only space/tab may surround it.
Repeated point, missing number, malformed exponent, trailing characters,
out-of-range storage and nonzero excess precision are distinct diagnostics
(`src/eval.c:7423-7609,39805-39848`). Errors from lexical conversion precede
structural errors because L1 finishes first; modifier failures are the only
ones reissued at the value location. P10 catches either kind.

## Test-vector seeds

| Vector | Rules | Input | Expected |
|---|---|---|---|
| V1 | E3,E6–E10 | Shape fixture in tests/run_notation.sh:70-97 | Indented record; issued date key, USD price default with JPY override, dates hoisted, final LF. |
| V2 | E1,E2,L1–L4,P8 | Empty, dotted, Unicode, NUL and ASCII identifier keys; controls, emoji, LF/tab, slash/quote in values | Quoted where needed; visible escapes; byte columns and exact values; comments discarded. |
| V3 | E4,E8–E10,P5,P7–P10 | Empty record/list; nothing/unknown; true/false; int64, bounded decimal, exponent, hex, signed infinity/NaN | Distinct sentinels and ordered values; numeric source spelling on write; exact errors for scalar root/live handle/invalid number. |
| V4 | E5–E8,P6–P9 | Root date matrix, nested empty lists before/after a date, arrays with conflicting defaults, record inside a USD array | Shared tag only where source hoists; within records fields unaffected; bare numeric USD values converted. |
| V5 | E3,P2–P4 | Year through second, clock, ISO zone, leap day, sub-cent USD, KWD/JPY, file/dir, mixed-sign and fractional durations | Precision and type tags as in source, UTC adjustment, warned time fractions, exact amount, lexical paths, normalization, calendar duration read refusal. |
| V6 | L1–L4,P1–P3,P5–P10 | Missing colon/tag/closer, both trailing commas, trailing content, malformed escape, invalid codepoint/money/date, typed scalar root | Exact first diagnostic and byte location or unlocated builtin message, wrapped unchanged by try. |
| V7 | E6,E8,E9,P2,P7,P8 | 72/73-char documents, tied currencies, duplicate keys, unknown tag on empty array vs on scalar | Boundary and stable tie ordering, duplicate replacement, deferred tag validation. |

## Limits and risks

The gBASIC implementation itself loses comments, may change number kind on
write/read, writes hour-only clocks with the date tag, and cannot read back
calendar durations; these are not corrected by inventing a new format. Java
strings cover Unicode text and embedded NUL; arbitrary invalid UTF-8 byte
strings are outside the shared Java string representation. The guard for an
unexpected lexical byte and the unknown-number checks after failing numeric
conversion have no ordinary reachable input in the current runtime.
