# FinioIso20022 — shared ISO 20022 XML adapter mechanics

## 1. Identity & Role
- **Program:** `finio_iso20022` (`stdlib/finio_iso20022.bas`, 196 lines)
- **Target Java class:** `org.gbasic.migration.stdlib.FinioIso20022`
- **Wave / Batch:** Wave 1 / `wave-1-04-finance-data-io`
- **Domain:** Shared XML parsing/extraction helpers for ISO 20022 financial message adapters (`camt.053`, `pain.001`, etc.).
- **Dependencies:** `finio` (`stdlib/finio.bas` → `org.gbasic.migration.stdlib.Finio`), `xml` (`org.gbasic.migration.runtime.GbXml`), `money` (`org.gbasic.migration.runtime.Money`).
- **Callers:** Downstream ISO 20022 adapters (e.g., `finio_pain001`).

## 2. Entry Contract
Library module with no top-level executable statements or global mutable state. All functions are pure over their arguments and the runtime currency registry:
- `namespace_prefix() -> String` (`stdlib/finio_iso20022.bas:24-26`)
- `declared_message(text) -> String` (`stdlib/finio_iso20022.bas:31-49`)
- `is_family(message, family) -> boolean` (`stdlib/finio_iso20022.bas:52-54`)
- `text_field(node, path, full_path, occurrence) -> Map<String, Object>` (`stdlib/finio_iso20022.bas:62-73`)
- `number_field(node, path, full_path, occurrence) -> Map<String, Object>` (`stdlib/finio_iso20022.bas:75-85`)
- `amount_field(node, path, full_path, occurrence) -> Map<String, Object>` (`stdlib/finio_iso20022.bas:91-116`)
- `decimal_field(node, path, full_path, occurrence, ccy) -> Map<String, Object>` (`stdlib/finio_iso20022.bas:122-142`)
- `money_of(ccy, text) -> Money | UNKNOWN` (`stdlib/finio_iso20022.bas:144-152`)
- `is_decimal(s) -> boolean` (`stdlib/finio_iso20022.bas:154-179`)
- `all_digits(s) -> boolean` (`stdlib/finio_iso20022.bas:181-195`)

## 3. Files, Keys & Record Layouts
No direct file I/O. Operates on raw UTF-8 byte strings (`declared_message`) and parsed `xml` element maps (`node` from `GbXml.parse`).
Field result records carry:
- `status`: `"ok"`, `"unknown"`, or `"invalid"`
- `value`: typed value (`String`, `GbNumber`/`long`, `Money`) or `UNKNOWN`
- `raw`: original text string or `UNKNOWN`
- `location`: `finio.location("xml", { path: full_path, occurrence: occurrence })`
- `currency` (for `amount_field` and `decimal_field`): currency code string or `UNKNOWN`
- `why` (when `status == "invalid"`): exact diagnostic message.

## 4. Precision, Date & Quirk Notes
- Byte-oriented scanning in `declared_message` and `is_family`: scans UTF-8 bytes after `"urn:iso:std:iso:20022:tech:xsd:"` accepting ASCII lowercase `a-z`, digits `0-9`, and `.`; stops at the first other byte.
- `money_of(ccy, text)` constructs `Money` directly from decimal text (no binary `double` intermediate); traps errors and returns `UNKNOWN` for unknown currency or unparseable/excess-precision text.
- `is_decimal(s)` allows an optional leading `'-'` at byte index 0 only, at most one `'.'`, ASCII digits `0-9`, and requires at least one digit (`dots <= 1 && digits > 0`). Leading `'+'` is rejected; `"-."` and `"."` are rejected.
- `all_digits(s)` requires non-empty string of ASCII `'0'..'9'` exclusively.
- `text_field` returns `unknown` with `raw: unknown` if element absent, and `unknown` with `raw: t` (untrimmed text) if element is present but trims to empty.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| ISO-R01 | `24-26` | `namespace_prefix()` | Return constant | `"urn:iso:std:iso:20022:tech:xsd:"` |
| ISO-R02 | `31-35` | `declared_message(text)`: prefix absent | `byte_find` returns nothing | `""` |
| ISO-R03 | `36-48` | `declared_message(text)`: prefix found | Scan bytes `[a-z0-9.]` after prefix until first non-matching byte or EOF | Extracted message ID (e.g. `"camt.053.001.08"`) |
| ISO-R04 | `52-54` | `is_family(message, family)` | `byte_count(message) > byte_count(family)` and starts with `family + "."` | `true` or `false` |
| ISO-R05 | `62-67` | `text_field`: `xml.find(node, path)` is `unknown` | Build `xml` location `(full_path, occurrence)` | `{ status: "unknown", value: unknown, raw: unknown, location }` |
| ISO-R06 | `68-71` | `text_field`: element present, `trim(xml.text(n))` empty | Preserve untrimmed `t` as `raw` | `{ status: "unknown", value: unknown, raw: t, location }` |
| ISO-R07 | `72` | `text_field`: non-empty trimmed text | Return trimmed value and untrimmed `raw` | `{ status: "ok", value: trim(t), raw: t, location }` |
| ISO-R08 | `75-79` | `number_field`: underlying `text_field` not `"ok"` | Propagate `text_field` result | `unknown` record |
| ISO-R09 | `80-83` | `number_field`: `!all_digits(f.value)` | Mark invalid | `{ status: "invalid", value: unknown, raw: f.raw, location: f.location, why: "expected a count, found '" + f.value + "'" }` |
| ISO-R10 | `84` | `number_field`: all digits | Parse exact number `GbNumber.parse(f.value)` | `{ status: "ok", value: number, raw: f.raw, location: f.location }` |
| ISO-R11 | `91-96` | `amount_field`: element absent | Build `xml` location | `{ status: "unknown", value: unknown, raw: unknown, location, currency: unknown }` |
| ISO-R12 | `97-101` | `amount_field`: trimmed text empty | Keep trimmed `t` (`""`) as `raw` | `{ status: "unknown", value: unknown, raw: t, location, currency: unknown }` |
| ISO-R13 | `102-105` | `amount_field`: `Ccy` attr missing/empty | Mark invalid | `{ status: "invalid", value: unknown, raw: t, location, currency: unknown, why: "the amount carries no Ccy attribute, so it is a number in no currency" }` |
| ISO-R14 | `106-109` | `amount_field`: `!is_decimal(t)` | Mark invalid | `{ status: "invalid", value: unknown, raw: t, location, currency: ccy, why: "'" + t + "' is not a decimal amount" }` |
| ISO-R15 | `110-114` | `amount_field`: `money_of(ccy, t)` is `unknown` | Mark invalid | `{ status: "invalid", value: unknown, raw: t, location, currency: ccy, why: "'" + ccy + "' is not a currency this build knows" }` |
| ISO-R16 | `115` | `amount_field`: valid money | Return `Money` | `{ status: "ok", value: m, raw: t, location, currency: ccy }` |
| ISO-R17 | `122-126` | `decimal_field`: `text_field` not `"ok"` | Propagate `text_field` result | `unknown` record |
| ISO-R18 | `127-130` | `decimal_field`: `!is_decimal(f.value)` | Mark invalid | `{ status: "invalid", value: unknown, raw: f.raw, location: f.location, currency: ccy, why: "'" + f.value + "' is not a decimal amount" }` |
| ISO-R19 | `131-135` | `decimal_field`: `ccy` empty | Mark invalid | `{ status: "invalid", value: unknown, raw: f.raw, location: f.location, currency: unknown, why: "this total has no currency of its own and its context declares none" }` |
| ISO-R20 | `136-140` | `decimal_field`: `money_of(ccy, f.value)` is `unknown` | Mark invalid | `{ status: "invalid", value: unknown, raw: f.raw, location: f.location, currency: ccy, why: "'" + ccy + "' is not a currency this build knows" }` |
| ISO-R21 | `141` | `decimal_field`: valid money | Return `Money` | `{ status: "ok", value: m, raw: f.raw, location: f.location, currency: ccy }` |
| ISO-R22 | `144-152` | `money_of(ccy, text)` | Try `money.of(ccy, text)`; catch error → `unknown` | `Money` or `UNKNOWN` |
| ISO-R23 | `154-179` | `is_decimal(s)` | Check optional leading `'-'`, `<=1` `'.'`, all other bytes ASCII digits, `>=1` digit | `boolean` |
| ISO-R24 | `181-195` | `all_digits(s)` | Non-empty and every byte `'0'..'9'` | `boolean` |

## 6. External Calls & Error Propagation
- Calls `finio.location("xml", ...)`, `xml.find`, `xml.text`, `xml.attr`, and `money.of`.
- Only `money_of` catches and suppresses errors (returning `UNKNOWN`). Malformed XML errors in callers propagate from `GbXml`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| ISO-V01 | R01–R04 | `<Document xmlns="urn:iso:std:iso:20022:tech:xsd:pain.001.001.03">` | `declared_message` = `"pain.001.001.03"`; `is_family(..., "pain.001")` = `true`; `is_family(..., "pain.001.001.03")` = `false`; missing prefix → `""` |
| ISO-V02 | R05–R07 | `<R><A>  hi </A><B>   </B></R>` | `text_field("A")` → `ok`, `value="hi"`, `raw="  hi "`; `"B"` → `unknown`, `raw="   "`; `"C"` → `unknown`, `raw=UNKNOWN` |
| ISO-V03 | R08–R10 | `<R><N>42</N><Bad>12a</Bad></R>` | `number_field("N")` → `ok`, `42`; `"Bad"` → `invalid`, `why="expected a count, found '12a'"` |
| ISO-V04 | R11–R16 | `<R><A Ccy="USD">12.34</A><NoCcy>10</NoCcy><BadAmt Ccy="USD">1.2.3</BadAmt><BadCcy Ccy="ZZZ">10</BadCcy><Empty Ccy="USD"> </Empty></R>` | `"A"` → `ok`, `Money(USD, 12.34)`; `"NoCcy"` → `invalid` (no Ccy); `"BadAmt"` → `invalid` (not decimal); `"BadCcy"` → `invalid` (unknown currency); `"Empty"` → `unknown` |
| ISO-V05 | R17–R21 | `<R><S>99.50</S><Bad>abc</Bad></R>` with `ccy="EUR"`, `""`, `"ZZZ"` | `"S"` + `"EUR"` → `ok`, `Money(EUR, 99.50)`; `""` → `invalid` (no context currency); `"ZZZ"` → `invalid`; `"Bad"` → `invalid` |
| ISO-V06 | R22–R24 | `is_decimal`: `""`, `"."`, `"-."`, `"-0.5"`, `"12.34"`, `"+1"`, `"1-2"`; `all_digits`: `""`, `"09"`, `"9a"` | `false`, `false`, `false`, `true`, `true`, `false`, `false`; `false`, `true`, `false` |

## 8. Open Questions, Dead Code & Risks
- None. All lines `1..196` are reachable and mapped. `stdlib/finio_iso20022.bas:168` (`i = i`) is a no-op branch for leading `'-'`.
