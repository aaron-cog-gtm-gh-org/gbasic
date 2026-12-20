# ari_discover_infer — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `examples/ari_discover_infer.bas` (lines 1–61)
- **Target Java class:** `org.gbasic.migration.examples.AriDiscoverInfer`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** ARI discovery Phase 1 example comparing anchor-relative vs fixed-column specification inference over a fixture corpus
- **Callers:** Standalone CLI program (`GBASIC_PATH=stdlib ./gbasic examples/ari_discover_infer.bas [count]`)
- **Callees:** `stdlib/ari_discover.bas` (`ari_discover.infer`) → `org.gbasic.migration.stdlib.AriDiscover`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/ari_discover_infer.bas:14-61`) → `public static void main(String[] args)`
- **Arguments:**
  - `args` empty: defaults `want = 8`.
  - `args[0]` present: `want = number(args[0])` (parsed as numeric count of sources to load from `truth.json`).
- **Globals / Environment:** Relative path `"examples/fixtures/ari_discover/"` resolved against current working directory (repo root).
- **Exit status:** `0` on normal completion.

## 3. Files, Keys & Record Layouts
- **Input files:**
  - `examples/fixtures/ari_discover/truth.json`: JSON object with `sources` array of `{ id: string, file: string, ... }`.
  - `examples/fixtures/ari_discover/<source.file>` for each selected source `0 <= i < min(want, count(truth.sources))`.
- **Source list record:** `[{ id: truth.sources[i].id, text: <file contents> }, ...]`.
- **Output files:** None; writes only to stdout.

## 4. Precision, Date & Quirk Notes
- **Numeric formatting:** Scorecard numbers (`parsed`, `sources`, `rows`, `unknown_rate`, `positional_dependence`, `anchor_stability`, `layouts`) are formatted via gBASIC `string(...)` (`GbPrint.format(...)`), preserving exact integer vs decimal/double representation.
- **Boolean formatting:** `string(allow)` formats as `"false"` / `"true"`.
- **Count clamping:** Loop runs `i = 0` while `i < want`, checking `if i < count(truth.sources)` before loading. If `want <= 0`, `sources` is empty and `infer` raises before printing.
- **Array roots:** Dotted access on an array projects the field from every record, with `unknown` for a missing field. Thus `[]` reaches the empty-corpus refusal, but `[{}]` fails at the later `.file` access (`29:27`). A non-record element in a projection raises with its index and kind.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `ADI-R01` | `17-21` | `count(args) == 0` vs `> 0` | Sets `dir = "examples/fixtures/ari_discover/"`, `want = 8`, or `want = number(args[0])` if argument supplied. | Determines number of corpus sources to load. |
| `ADI-R02` | `23-33` | Always | Reads and JSON-decodes `dir + "truth.json"`. Loops `i = 0` while `i < want`; if `i < count(truth.sources)`, reads `dir + truth.sources[i].file` and appends `{ id, text }` to `sources`. | Populates `sources` list. |
| `ADI-R03` | `35-42` | For each `allow` in `[false, true]`, when `not p.ok` | Calls `p = ari_discover.infer(sources, { allow_fixed_columns: allow })`. | Prints `"=== allow_fixed_columns: " + string(allow) + " ==="`, `"  refused: " + p.message`, and blank line `""`; skips scorecard/questions (`continue`). |
| `ADI-R04` | `43-59` | For each `allow` in `[false, true]`, when `p.ok` is true | Formats `p.spec`, `p.scorecard` fields, and `p.questions`. | Prints `p.spec`, blank line, 6 aligned scorecard lines (`sources parsed`, `rows extracted`, `unknown rate`, `positional dependence`, `anchor stability` with `layouts`, `not computable` joined by `", "`), then for each question `q`: `"  QUESTION [" + q.field + "] " + q.why` and each option `"      - " + opt`, then blank line `""`. |

## 6. External Calls & Error Propagation
- `decode(read(t))` and `read(s)`: file/JSON errors propagate if fixture files are missing or unreadable.
- `number(args[0])`: throws gBASIC numeric conversion error if `args[0]` is non-numeric.
- `ari_discover.infer(sources, { allow_fixed_columns: allow })`: returns a proposal map with an `ok` boolean when inference returns normally. An empty corpus raises a runtime error instead of returning a proposal.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `ADI-V01` | `ADI-R01`, `ADI-R02`, `ADI-R04` | No args (default `want = 8`), repo fixtures | Byte-exact stdout match vs native `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_infer.bas`, empty stderr, exit 0. |
| `ADI-V02` | `ADI-R01`, `ADI-R02`, `ADI-R04` | `args = ["3"]` | Byte-exact stdout match vs native `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_infer.bas 3`. |
| `ADI-V03` | `ADI-R01`, `ADI-R02`, `ADI-R03` | `args = ["0"]` (empty sources, valid truth file) | The first call to `infer` raises `ari_discover.profile_corpus: no sources` (code 2000, `stdlib/ari_discover.bas:951:9`) before either heading or the `not p.ok` branch. Stdout is empty; exit 1. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no open questions.
- Relies on `examples/fixtures/ari_discover/truth.json` and referenced `.rpt` files relative to the working directory.
