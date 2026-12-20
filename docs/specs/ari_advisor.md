# ari_advisor — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `stdlib/ari_advisor.bas` (lines 1–354)
- **Target Java class:** `org.gbasic.migration.stdlib.AriAdvisor`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** Optional LLM naming advisor for ARI discovery proposals (Phase 4) with strict privacy minimization, structural masking, and explicit human adoption
- **Callers:** `tests/ari_advisor/advisor_test.bas`, external callers combining `ari_discover` + `llm`
- **Callees:** `stdlib/llm.bas` (`llm.ask_json`) → `Llm.askJson`, `stdlib/ari.bas` → `Ari`, `stdlib/ari_discover.bas` → `AriDiscover`

## 2. Entry Contract
Exported library functions (with gBASIC parameter defaults):
1. `modes()` (`68-70`) → `List<String>` `["off", "local", "redacted", "full"]`
2. `default_options()` (`72-82`) → `Map<String, Object>` `{ mode: "redacted", prompt_version: "ari-advisor-2", max_fields: 24, max_examples: 3, domain: nothing }`
3. `_options(given)` (`84-105`) → validates and merges options record (package/public helper used internally and testable)
4. `mask(text)` (`110-131`) → structurally masks digits to `'9'`, ASCII lowercase to `'x'`, ASCII uppercase to `'X'`, preserving all other characters
5. `evidence(proposal, options = nothing)` (`135-197`) → builds bounded evidence package from `proposal` (never reads report text)
6. `_name_system(o)` (`203-221`) → builds system prompt string for naming advisor (used by `advise_names` and tested directly in `tests/ari_advisor/advisor_test.bas:101-105`)
7. `advise_names(proposal, model, options = nothing)` (`230-303`) → calls `llm.ask_json`, attaches `advice` beside matched fields without changing `f.name`, attaches `advisor` provenance record
8. `adopt(proposal, derived_name)` (`308-352`) → adopts advice for a single field by `derived_name`, sets `name_was`, updates `name`, marks `advice.adopted = true`, and rewrites `field <old>:` line in `proposal.spec` if present

**Value / Copy semantics:** gBASIC records and lists have value semantics (assignments copy). `advise_names` and `adopt` must not mutate the caller's input `proposal` map or its nested `fields` / field / advice maps in place.

## 3. Files, Keys & Record Layouts
- **No direct file I/O** in `ari_advisor.bas` (replay files are handled inside `Llm.replay` / `Llm.askJson`).
- **Evidence package record (`evidence`, lines 190–196):**
  - `mode`: string
  - `prompt_version`: string
  - `row_signature`: string (`proposal.family.signature` if present, else `""`)
  - `row_count`: number (`proposal.family.count` if present, else `0`)
  - `headings`: list (`proposal.labels.headings` if present, else `[]`)
  - `totals`: list (`proposal.labels.totals` if present, else `[]`)
  - `fields`: list of `{ derived_name, type, anchored: !f.positional, example }` capped at `o.max_fields`
- **Advice record attached to field (`290-293`):**
  - `{ proposed: string, why: string, adopted: false, source: "llm" }`
- **Advisor provenance record (`256-260`, `266`, `271`):**
  - `{ prompt_version, mode, fields_sent, answered, suggestions[, why] }`

## 4. Precision, Date & Quirk Notes
- **Masking (`110-131`):** ASCII-only character classes: `'0'..'9'` → `'9'`, `'a'..'z'` → `'x'`, `'A'..'Z'` → `'X'`, all other code points unchanged.
- **JSON encoding for `llm.ask_json` (`254`):** `encode(pkg)` must produce the exact same canonical JSON as native gBASIC so `Llm.replay` fingerprint matches recorded replay fixtures in `tests/ari_advisor/replay/*.json`!
- **Regex rewrite in `adopt` (`347-348`):** `(?m)^([ \t]*field[ ]+)<derived_name>([ ]*:)` replaced with `$1<new_name>$2`. Note: in Java `Matcher.replaceAll`, `$1` and `$2` work identically when `new_name` is escaped via `Matcher.quoteReplacement(new_name)`.
- **`max_fields` comparison (`140`):** stops loop when `n >= o.max_fields` (supports exact integer/number values).
- **`default_options().domain`:** `GbPrint.Missing.NOTHING` (not Java `null` or `UNKNOWN`), matching `is_nothing(o.domain)`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `AAD-R01` | `68-70` | `modes()` | Returns 4-element list. | `["off", "local", "redacted", "full"]`. |
| `AAD-R02` | `72-82` | `default_options()` | Returns defaults map. | `{ mode: "redacted", prompt_version: "ari-advisor-2", max_fields: 24, max_examples: 3, domain: nothing }`. |
| `AAD-R03` | `84-91` | `_options(given)` with `is_nothing(given)` or non-record | If `nothing`, returns defaults. If not a record, raises error. | Error `"ari_advisor: options must be a record"`. |
| `AAD-R04` | `92-99` | `_options(given)` with unknown key `k` | Checks each key of `given` against `keys(default_options())`. | Error `"ari_advisor: unknown option '" + k + "' (known: " + join(known, ", ") + ")"`. |
| `AAD-R05` | `100-104` | `_options(given)` with unknown `o.mode` | Validates `o.mode` in `modes()`. | Error `"ari_advisor: unknown mode '" + string(o.mode) + "' (known: " + join(modes(), ", ") + ")"`. |
| `AAD-R06` | `110-131` | `mask(text)` | Maps ASCII digits→`9`, lowercase→`x`, uppercase→`X`, other chars unchanged. | Structurally masked string. |
| `AAD-R07` | `135-155` | `evidence(proposal, options)` fields loop | Iterates `proposal.fields` up to `o.max_fields`. Reads `f.example` if present and not `unknown` (else `""`). Masks `ex` iff `o.mode == "redacted"`. | Appends `{ derived_name: f.name, type: string(f.type), anchored: !f.positional, example: ex }`. |
| `AAD-R08` | `157-197` | `evidence` labels & family extraction | Copies `proposal.labels.headings` / `totals` if present (default `[]`). Reads `proposal.family.signature` (default `""`) and `proposal.family.count` (default `0`). Never reads report text or line numbers. | Returns 7-key evidence map. |
| `AAD-R09` | `203-221` | `_name_system(o)` | If `o.domain` is not `nothing`: refuses non-string with `"ari_advisor: domain is a sentence saying what the report is, as text"`, else appends `" The report: " + o.domain + "."`. | Returns system prompt string (version 2, no hardcoded `"banking"`). |
| `AAD-R10` | `230-234` | `advise_names` with `o.mode == "off"` | Refuses before calling LLM. | Error `"ari_advisor.advise_names: mode is off; do not call the advisor"`. |
| `AAD-R11` | `248-251` | `advise_names` with `has(proposal, "ok") and not proposal.ok` | Refuses to advise on a refused proposal. | Error `"ari_advisor.advise_names: this proposal was refused (ok=false); there is nothing established to name"`. |
| `AAD-R12` | `253-274` | `advise_names` unusable LLM reply | Calls `llm.ask_json(model, _name_system(o), encode(pkg))`. If `is_unknown(reply)`: sets `prov.why = "the advisor did not return usable JSON"`. Else if `not has(reply, "names")`: sets `prov.why = "the advisor's reply carried no \`names\`"`. | Returns copy of `proposal` with `advisor: prov` (`answered: false`, `suggestions: 0`). |
| `AAD-R13` | `276-302` | `advise_names` valid reply with `names` | Sets `prov.answered = true`. For each `s` in `reply.names` having `derived_name` and `proposed`: for each field matching `fields[i].name == s.derived_name`, attaches `advice: { proposed, why (default ""), adopted: false, source: "llm" }` without changing `fields[i].name`, increments `prov.suggestions`. | Returns copy of `proposal` with updated `fields` and `advisor: prov`. |
| `AAD-R14` | `308-333` | `adopt(proposal, derived_name)` | Searches `fields` for `name == derived_name`. If found without `advice`: error `"ari_advisor.adopt: '" + derived_name + "' carries no advice to adopt"`. If found with `advice`: sets `advice.adopted = true`, `name_was = f.name`, `name = advice.proposed`. If not found: error `"ari_advisor.adopt: no field named '" + derived_name + "'"`. | Returns copy of `proposal` with adopted field; other fields untouched. |
| `AAD-R15` | `339-351` | `adopt` when `has(out, "spec") and is_string(out.spec)` | Rewrites multiline regex `^([ \t]*field[ ]+)<derived_name>([ ]*:)` to `$1<new_name>$2` in `out.spec`. | Updated `out.spec` carrying the adopted field name. |

## 6. External Calls & Error Propagation
- Calls `llm.ask_json(model, system, encode(pkg))` (`254`); transport/replay errors from `Llm` propagate uncaught.
- All validation/refusal errors raise `GbRuntimeException` with exact native error messages.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `AAD-V01` | `AAD-R01`–`AAD-R02`, `AAD-R06`–`AAD-R09`, `AAD-R13`–`AAD-R15` | Full port of `tests/ari_advisor/advisor_test.bas` (30 checks) using `examples/fixtures/ari_discover/01..08_branch_activity.rpt` and `tests/ari_advisor/replay` | All 30 checks pass with 0 mismatches; replay fingerprint matches recorded fixture without network. |
| `AAD-V02` | `AAD-R03`–`AAD-R05`, `AAD-R09` | Invalid options (non-record, unknown key `redact`, unknown mode `sideways`, non-string `domain`) | Exact native error strings. |
| `AAD-V03` | `AAD-R10`–`AAD-R11` | `mode: "off"`, refused proposal (`ok: false` from null corpus) | Exact native error strings. |
| `AAD-V04` | `AAD-R12` | Mock transport/model returning non-JSON (`unknown`) or JSON without `names` | `advisor.answered == false`, exact `advisor.why`, proposal fields unchanged. |
| `AAD-V05` | `AAD-R14`–`AAD-R15` | `adopt` on missing field name, field without advice, field with advice + multiline `spec` | Exact refusal messages; single-field adoption rewrites `field <old>:` in `spec` and leaves input proposal unmutated. |

## 8. Open Questions, Dead Code & Risks
- Note lines 167–173 in `stdlib/ari_advisor.bas`: `if o.mode = "redacted"` copies `heads` element-by-element without masking headings (structural copy). Preserve exact behavior.
- Note replay fingerprint sensitivity: `encode(pkg)` key order (`mode`, `prompt_version`, `row_signature`, `row_count`, `headings`, `totals`, `fields`, and field keys `derived_name`, `type`, `anchored`, `example`) and `_name_system(o)` text must match native byte-for-byte for `tests/ari_advisor/replay/*.json` to replay cleanly.
