# ari_discover_review — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `examples/ari_discover_review.bas` (lines 1–175)
- **Target Java class:** `org.gbasic.migration.examples.AriDiscoverReview`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** ARI discovery Phase 3 review loop demonstrating variant detection, JSON-serialized review decisions via `refine`, refusal of unmatched decisions, rule explanations, and unexplained text reporting
- **Callers:** Standalone CLI program (`GBASIC_PATH=stdlib ./gbasic examples/ari_discover_review.bas`)
- **Callees:** `stdlib/ari_discover.bas` (`ari_discover.variants`, `ari_discover.infer`, `ari_discover.refine`, `ari_discover.explain`, `ari_discover.unexplained`) → `org.gbasic.migration.stdlib.AriDiscover`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/ari_discover_review.bas:60-175`) → `public static void main(String[] args)`
- **Arguments:** `args` is accepted and ignored.
- **Helper functions:**
  - `slurp(path)` (`18-21`): reads file contents as UTF-8 string.
  - `load_corpus(dirpath, prefix, suffix, n)` (`23-32`): loads `n` numbered files `01`..`n` using `id = prefix + replace(mid(string(100 + i), 1, 2), " ", "0")`.
  - `report(label, v)` (`34-50`): prints formatted variant analysis summary and returns `nothing`.
  - `padn(s, w)` (`52-58`): left-pads `s` with spaces to width `w` (or returns `s` unchanged if `w - len(s) <= 0`).
- **Exit status:** `0` on normal completion.

## 3. Files, Keys & Record Layouts
- **Input files:**
  - 24 branch activity reports: `examples/fixtures/ari_discover/01_branch_activity.rpt` .. `24_branch_activity.rpt` (loaded with IDs `"01_branch"` .. `"24_branch"`).
  - 5 teller session variants: `examples/fixtures/ari_discover/variants/t01_teller_session.rpt` .. `t05_teller_session.rpt` (IDs `"t01"` .. `"t05"`).
- **Review JSON payload (`127-130`):**
  - `[{ decision: "rename_field", field: p.fields[0].name, to: "posted_on" }, { decision: "field_type", field: p.fields[1].name, as: "text" }]`
  - Encoded with gBASIC `encode(review)` (compact JSON preserving key insertion order) and decoded back with `decode(on_the_wire)` before passing to `ari_discover.refine`.
- **Output files:** None; writes only to stdout.

## 4. Precision, Date & Quirk Notes
- **UTF-8:** Section headers contain `§` (`§13`, `§10`, `§12`).
- **Report bytes:** A BOM or malformed UTF-8 in a report is not stripped or replaced. Review counts characters as native does and writes the original bytes whenever an excerpt contains them.
- **`encode` byte length:** `len(on_the_wire)` is the string length of the JSON emitted by gBASIC `encode(...)` (compact JSON, no spaces after `:` or `,`, insertion-ordered keys). Using `GbCodec.encode` preserves exact formatting and byte length.
- **Zero-padding idiom (`27`):** `mid(string(100 + i), 1, 2)` takes 0-based index 1, length 2 of `"101"`..`"124"` → `"01"`..`"24"`.
- **Conditional `split` line (`42-45`):** `if not is_unknown(v.split)` prints `"     split serves    " + v.split.served + " / " + v.split.sources`; omitted when `v.split` is `unknown`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `ADR-R01` | `18-32`, `61-71` | Always | Loads 24 branch reports (`01_branch`..`24_branch`) and 5 teller reports (`t01`..`t05`). | Populates `branches` (24) and `tellers` (5). |
| `ADR-R02` | `34-58`, `73-83` | Always | Calls `ari_discover.variants(branches)` and formats via `report(...)`. | Prints §13 banner and negative-control report (`ANSWER one`, no `split serves` line when `v.split` is `unknown`). |
| `ADR-R03` | `89-99` | Always | Builds `mixed` from first 8 `branches` + all 5 `tellers`; calls `ari_discover.variants(mixed)`. | Prints mixed-corpus report including `split serves` line (`v.split` not `unknown`) and `ANSWER split`. |
| `ADR-R04` | `103-104` | Always | Calls `ari_discover.variants(mixed, { minimum_variant_sources: 6 })`. | Prints insufficient-evidence report (`ANSWER more_samples` or configured recommendation). |
| `ADR-R05` | `106-141` | Always | Builds `eight` (first 8 `branches`), calls `p = ari_discover.infer(eight)`, constructs 2-item `review`, round-trips via `encode`/`decode`, calls `revised = ari_discover.refine(eight, p, decode(on_the_wire))`. | Prints §10 banner, proposed field/question counts, `"the review, written down (<N> bytes):"` + JSON, and `"the specification it produces:"` with every line of `revised.spec` prefixed by `"  "`. |
| `ADR-R06` | `146-156` | Always (`on error goto next`) | Calls `ari_discover.refine(eight, p, [{ decision: "rename_field", field: "acct_no", to: "account" }])`; traps refusal error, clears error, restores `on error stop`. | Prints `"a decision that matches nothing is refused, not ignored:"` and `"  " + error.message`. |
| `ADR-R07` | `158-163` | Always | Calls `ari_discover.explain(p)`. | Prints §12 banner and rule explanation for `p`. |
| `ADR-R08` | `165-174` | Always | Calls `ari_discover.explain(ari_discover.unexplained(eight, p.spec))`. | Prints inverse banner and unexplained shapes report. |

## 6. External Calls & Error Propagation
- `ari_discover.refine` at line 147: error trapped via `on error goto next` / `if error then ... error.clear() end if` / `on error stop`.
- All other `ari_discover.*` and `slurp` calls propagate errors uncaught.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `ADR-V01` | `ADR-R01`–`ADR-R08` | No args; repo fixtures (`examples/fixtures/ari_discover/`) | Byte-exact stdout match vs native `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_review.bas` (843 lines), empty stderr, exit 0. |
| `ADR-V02` | `padn` helper (`52-58`) | `padn("1", 3)` → `"  1"`, `padn("1234", 3)` → `"1234"` | Exact padding and no-truncation when `len(s) >= w`. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no open questions.
- Runtime is ~15–20 seconds natively due to running `variants` across 24+13 sources; Java should run faster while producing byte-identical stdout.
