# ari_discover_profile — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `examples/ari_discover_profile.bas` (lines 1–34)
- **Target Java class:** `org.gbasic.migration.examples.AriDiscoverProfile`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** ARI discovery Phase 0 example profiling a single print-image report (structure, row families, and page furniture)
- **Callers:** Standalone CLI program (`GBASIC_PATH=stdlib ./gbasic examples/ari_discover_profile.bas [report.rpt]`)
- **Callees:** `stdlib/ari_discover.bas` (`ari_discover.profile`, `ari_discover.explain`) → `org.gbasic.migration.stdlib.AriDiscover`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/ari_discover_profile.bas:8-34`) → `public static void main(String[] args)`
- **Arguments:**
  - `args` empty: defaults `path = "examples/fixtures/ari_discover/01_branch_activity.rpt"`.
  - `args[0]` present: `path = args[0]`.
- **Globals / Environment:** Reads file at `path` relative to current working directory (or absolute path).
- **Exit status:** `0` on normal completion; `1` when the report cannot be read.

## 3. Files, Keys & Record Layouts
- **Input file:** Text report at `path` (default `examples/fixtures/ari_discover/01_branch_activity.rpt`).
- **Profile object `p`:** `AriDiscover.Profile` returned by `ari_discover.profile(text)`, containing `furniture` (`why`, `lines`, `pages`, `evidence`, `offsets` of `{ offset, shape }`).
- **Output files:** None; writes only to stdout.

## 4. Precision, Date & Quirk Notes
- Reads byte text via `GbFs.readLenient`: native `read` retains a UTF-8 BOM without a warning and accepts malformed UTF-8. The profile's byte count includes those bytes.
- Integer counts (`count(p.furniture.lines)`, `p.furniture.pages`, `off.offset`) formatted as exact integers.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `ADP-R01` | `11-16` | `count(args) == 0` vs `> 0` | Sets `path` to default fixture or `args[0]`, reads file text, calls `p = ari_discover.profile(text)`. | Produces profile `p`. |
| `ADP-R02` | `18-19` | Always | Calls `ari_discover.explain(p)`. | Prints explanation text followed by blank line `""`. |
| `ADP-R03` | `24-25` | `p.furniture.why != ""` (e.g. single-page report where furniture cannot be distinguished) | Formats refusal reason. | Prints `"furniture: " + p.furniture.why`. |
| `ADP-R04` | `26-33` | `p.furniture.why == ""` (multi-page report with identified furniture) | Formats furniture summary and iterates `p.furniture.offsets`. | Prints `"furniture: " + count(lines) + " lines over " + pages + " pages, by " + evidence`, then for each `off`: `"  offset " + off.offset + "  " + off.shape`. |

## 6. External Calls & Error Propagation
- `read(f)`: a file error raises code `1004` at `examples/ari_discover_profile.bas:16:5`, with the requested path and the filesystem reason.
- `ari_discover.profile(text)` and `ari_discover.explain(p)`: pure deterministic calls.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `ADP-V01` | `ADP-R01`, `ADP-R02`, `ADP-R04` | No args (default multi-page `01_branch_activity.rpt`) | Byte-exact stdout match vs native `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_profile.bas`, empty stderr, exit 0. |
| `ADP-V02` | `ADP-R01`, `ADP-R02`, `ADP-R03` | Single-page report file (e.g. temp fixture without form feed / page headers) | Takes `p.furniture.why != ""` branch; byte-exact stdout match vs native. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no open questions.
