# FinioRegistry — financial format discovery and acquisition queue

Source: [stdlib/finio_registry.bas](../../stdlib/finio_registry.bas), wave 1,
batch `wave-1-05-finance-data-io`. The library records formats not yet backed
by adapters. Native callers include the financial-adapter cookbook and
[`tests/finio/registry_test.bas`](../../tests/finio/registry_test.bas);
`finio_all.adapters()` supplies their adapter lists. The library loads
`finio.bas` only (44–46). It has no standalone entry, persistent state, startup
effects, or filesystem/network I/O. Evidence URLs are data, not requests.

## Entry and record contracts

All arguments are read-only arrays of records; exports use zero-based arrays
and return gBASIC values, with no by-reference writes. Only the fields shown
are used; read order and absent-field failures are below.

| Native export | Argument fields | Result |
|---|---|---|
| `queue()` | None | Five discovery-entry records in source order. |
| `all(adapters)` | Each adapter's `registry_entry`, whose `id` is the merge key; the adapter's outer ID is ignored | Queue records followed by adapter-owned entries, unchanged and in caller order. |
| `by_acquisition_class(entries)` | `acquisition_class`, then `id` | Ordered record from each class to its array of IDs. |
| `implementable(entries)` | `implementation_allowed` first, `acquisition_class` only on true, `id` only for an admitted class | Array of admitted IDs. |
| `blocked(entries)` | `acquisition_class` first; `id` and optional `blocked_by` only for an admitted class | Array of ordered records `{id, acquisition_class, blocked_by}`. |
| `design_domains()` | None | Ordered array of 22 literal domain labels. |
| `coverage(entries)` | `family` | Ordered record `{entries, families_present, design_domains, note}`. |

## Exact data, precision and quirks

Registry fields retain their literal order, text, and type. The five shared
rows all have `implementation_allowed=true`, both redistribution flags
`false`, `state="discovered"`, all four status fields `"not_started"`, empty
`test_vectors` and `known_extensions`, `last_reviewed="2026-09-15"` and
`next_review_due="2027-09-15"`. All present sources have ordered fields
`source_type, source_url_or_reference, date_retrieved, note` and the literal
retrieval date `2026-09-15`; all present watches have `kind, reference, watching`.
Dates and revision identifiers are text, not parsed dates or numbers; only counts
are computed (exact integers). No money, rounding, or clock is involved.

| Rule | Source lines | Fixed row in queue order (identity, descriptive fields and evidence are literal at the cited lines) |
|---|---|---|
| Q01 | 61–105 | `swift.mt940`, cash management; ID/name/domain/authority/description/representation/transport (71–78), no revisions (79), Huntington/bank/vendor implementation-guide reference and authoritative-Swift caveat (80–84); `DE_FACTO`, non-public, no `blocked_by`; one `:86:` variant, periodic, Huntington document watch for `:61:`/`:86:` (85–105). |
| Q02 | 115–150 | `x12.820`, payments; identity/description (115–122), no revisions (123), X12 licensing standards-body reference (124–128); `CONTROLLED`, non-public, licence tier/quote and person-acquisition blocker, no variants, periodic, X12 licensing registry-page watch (129–150). |
| Q03 | 154–187 | `iso8583`, cards; identity/description (154–161), revisions `1987, 1993, 2003`, no evidence sources (162–163); `CONTROLLED`, non-public, purchasing/scheme-agreement blocker, one scheme variant (164–178); explicitly dormant, no watch, standard review texts (179–187). |
| Q04 | 191–225 | `fix`, securities; identity/description (191–198), revisions `4.2, 4.4, 5.0 SP2`, standards-body site and no-downloaded-spec caveat (199–204); `OPEN`, public, free download, no `blocked_by`; one counterparties variant, periodic, FIX changelog watch (205–225). |
| Q05 | 229–264 | `x12.835`, healthcare remittance; identity/description (229–236), revision `005010X221`, licensing/examples standards-body reference (237–242); `CONTROLLED`, non-public, HIPAA does not make it free, implementation-guide blocker, no variants, periodic, X12 licensing registry-page watch (243–264). |

## Rules, calls and error propagation

| Rule | Source lines | Trigger and observable result |
|---|---|---|
| Q06 | 61–73, 107–114, 266–273 | Build and return a fresh queue; no validator here. BAI2, pain.001 and OFX are commented removals, not entries. |
| M01 | 283–293 | Start empty result and seen-ID list. For every queued row, call `finio.check_registry_entry` first (propagate failure); then reject duplicate with `finio_registry: '<id>' appears twice in the queue` (289:13), otherwise add ID and original row. A repeated queued ID cannot occur with the current literal data. |
| M02 | 294–303 | Read `a.registry_entry` (295:14) and `e.id` (296:27). Compare against all prior IDs and reject a queue/adapter **or adapter/adapter** collision with the same message: `finio_registry: '<id>' is in the queue AND has an adapter -- an implemented format's entry belongs with its adapter, and two copies drift` (297:13; code 2000). Otherwise append ID and original entry; do not call the validator on supplied entries. |
| C01 | 305–314 | Initialize all buckets from `finio.acquisition_classes()` in its order: OPEN, CONTROLLED, PUBLIC_VENDOR, DE_FACTO, HUMAN_REQUIRED, INSUFFICIENT. Append the ID for each entry, preserving order and repeats. Read the class (311:21), then ID (311:43), then resolve append target (311:9); an unrecognized string raises `unknown record field: <class>`; a nontext index raises `assignment index expects array[number] or record[string]`. |
| I01 | 321–331 | Read permission (324:13); compare with true. False skips the class and ID. Native mixed boolean/number equality compares the number's binary64 value to 1; exact decimal 0.999999999999999999 qualifies while 0.999999999999999900 does not. The Java port uses exact midpoint bounds for this comparison. Numeric 2, text `"true"` and `nothing` do not qualify. `unknown` raises `unknown cannot be used as a condition` (324:9); money and date/time compared with true raise their respective kind-mismatch errors (324:37). For true only, read class (325:67); OPEN, PUBLIC_VENDOR, DE_FACTO admit the ID (326:30), all others skip it. No normalization, state, or `spec_public` check. |
| B01 | 334–347 | Read class (337:74). CONTROLLED, HUMAN_REQUIRED and INSUFFICIENT match independently of permission. Start reason with `""`; if key `blocked_by` exists, use its value verbatim, including empty or missing-value sentinels. Then read ID (342:32) and append the three-field record. Other classes skip reason and ID. |
| D01 | 356–364 | Return the 22 literal strings in declaration order from `ACH and clearing` to `account aggregation`. |
| V01 | 366–379 | Read family (369:32); append only its first occurrence. Include all entries in the count, even with repeated families. No coverage-category mapping. Return design count from D01 and exact note: `§14 names 22 candidate domains. This registry holds <n> formats across <f> families. Formats named in §14 and absent here are absent because nobody has looked, not because they were ruled out.` Empty input gives 0 formats and 0 families with the same wording. |

Absent required record fields raise `unknown record field: <name>` (code
1003). These errors are neither caught nor printed by the library. The native
runner reports them on stderr as `runtime error at <source>:<line>:<column>:
<message>` and exits 1; successful probes exit 0 with no stderr. Java exposes
located errors to its caller rather than printing or exiting from a library.

## Source-derived test vectors

| Vector | Rules | Inputs and expected observations |
|---|---|---|
| R01 | Q01–Q06, M01, C01, I01, B01, D01, V01 | Native queue-only report: IDs `swift.mt940, x12.820, iso8583, fix, x12.835`; OPEN `[fix]`, CONTROLLED `[x12.820, iso8583, x12.835]`, DE_FACTO `[swift.mt940]`; three empty buckets; implementable `[swift.mt940, fix]`; three reasons in queue order; coverage 5/5/22. Compare full queue + report stdout bytes, empty stderr, status 0. |
| R02 | M02 | Add two unvalidated, minimal entries whose IDs differ from their outer adapter IDs. Keep them after the queue, in caller order; no adapters is R01. A queue clash on `fix` or two adapters with `extra` both exit 1 with the same 297:13 diagnostic template and no stdout. Missing adapter entry/entry ID fails at 295:14/296:27. |
| R03 | C01 | Feed all six classes in arbitrary order with a repeated OPEN ID; retain vocabulary order and repeated ID. Empty input still gives six empty buckets. OTHER and numeric class fail at 311:9; missing class and missing ID fail at 311:21/311:43; when both ID and class target are invalid, ID fails first. |
| R04 | I01 | Exercise all classes, true/false, exact decimal 1, 2, text and nothing; false does not require class or ID. Unknown and absent permission, admitted row with absent ID, and true with absent class raise the errors above. Empty input returns empty. |
| R05 | B01 | Select each blocked class; distinguish absent, provided and explicitly unknown reason. OPEN is skipped even when ID is absent. Admitted entry without ID and row without class fail at 342:32 and 337:74. Empty input returns empty. |
| R06 | D01, V01 | Empty and repeated families: two visibly different cases (0/0/22 and three rows `B, A, B` → 3/2/22 with `[B,A]`); missing family fails at 369:32. |

No same-stem stdout golden exists. R01 is a captured native caller transcript,
not a new output contract for direct library invocation. The literal
fixed-data duplicate in M01 cannot be stimulated without changing source.
The private helper functions at 50–59 are unused (including the catalogue
reference); they are not Java exports. Comments alone do not introduce
additional formats or imply that a specification was retrieved.
