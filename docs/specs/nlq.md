# nlq

## Identity and entry contract

Wave 0 leaf library, batch `wave-0-16-stdlib-utilities`. `stdlib/nlq.bas:4-22`
defines deterministic natural-language retrieval, prompt construction, lexical
review, and scalar settlement. It loads no modules and does not call a model,
open a database, execute SQL, write a cache, or access files. Consumers include
`examples/nlq_cookbook/05_the_prompt_it_builds.bas:1-36` and the offline fixtures
in `tests/run_nlq.sh:54-406`. Discovery catalog conversion reads supplied data,
not the discovery module (`stdlib/nlq.bas:843-885`).

All inputs are read-only gBASIC values. Records are ordered; arrays are zero
based. The catalog is `{tables:[{schema,table},...],columns:[{schema,table,column},...]}`;
schema can be empty. Notes may be present. No global state is changed. Missing
bracket fields are unknown; an absent dot field raises. Missing options use
fallbacks, but present nothing and unknown values are not replaced.

| Export | Inputs in order | Return and observable effect | Location |
|---|---|---|---|
| stopwords / terms | none / text | Ordered stop list / unique normalized terms | stdlib/nlq.bas:26-81 |
| vocabulary / exemplars | sample rows, options | Ordered column-ID maps to arrays of display values / single longest display value | stdlib/nlq.bas:145-227 |
| check_literals | grounding, vocabulary, question | Array of case disclosures | stdlib/nlq.bas:231-266 |
| prompt | grounding, catalog, vocabulary, question, options | Ordered system/user/estimated_tokens/budget/tables; throws on budget excess | stdlib/nlq.bas:286-392 |
| check_sql | SQL text, grounding, options | Array of lexical problems; does not execute SQL | stdlib/nlq.bas:413-493 |
| plan | catalog, vocabulary, question, options | Ordered success/refusal record; may raise before a plan exists | stdlib/nlq.bas:515-575 |
| interpret | plan, model text, options | Ordered ok/sql/problems/tables/question/key; throws for refused plan | stdlib/nlq.bas:666-694 |
| settle | reading, result rows | Ordered value/column/row_count/sql/tables/question/key; throws for refused reading | stdlib/nlq.bas:698-715 |
| options_from | catalog, options | Copy plus absent option declarations from its notes | stdlib/nlq.bas:729-808 |
| check_catalog / from_discovery | catalog | true / new catalog; refuses incompatible shape | stdlib/nlq.bas:811-885 |
| ground | catalog, question, options | Ordered grounding record with scores/evidence | stdlib/nlq.bas:894-1071 |
| check_answerable | grounding | true or throws with first blocker/no match | stdlib/nlq.bas:1410-1425 |

## Data layout and precision

Scores, widths, row counts and prompt token estimates are exact integers.
Limits, caps, floors and budgets follow runtime numeric comparisons, including
exact decimal comparisons, while token ratios use runtime division (default
2.5). Length in terms, sample exemplars, prompt budget and plan key's
loop counts code points; indexed key reads count UTF-8 bytes. IDs preserve
case and are sorted lexically only where specified. The 32-bit cache key is
an unkeyed, non-security identifier (not authentication/integrity protection).

## Rules and branches

| ID | Lines | Trigger and result |
|---|---|---|
| N1 | stdlib/nlq.bas:26-86 | Lower each character; retain the result when it compares lexically within a–z or 0–9, otherwise replace with a space. This includes a lowercase expansion such as İ → i plus combining dot. Drop length ≤1 and stop words before singularizing: >3 ending ies → y, ses → remove es, other final s except ss → remove s. Deduplicate in first appearance order. Identifier terms replace underscores before the same pipeline. |
| N2 | stdlib/nlq.bas:101-127 | Synonyms must be a record; each encountered term's non-unknown entry must be an array. Append original and lower/singularize each direct alternative with deduplication; do not expand alternatives recursively or filter them with stop words. |
| N3 | stdlib/nlq.bas:145-181 | Cap default 25. Per schema/table/column in input order, create a bucket even for an empty sample. Use values if present, otherwise one value. Stringify samples, add only distinct values while size ≤ cap (can collect cap+1), finally discard buckets over cap. |
| N4 | stdlib/nlq.bas:193-227 | Same sample input rules. Keep distinct strings per key and longest by code-point length, ties favor first. Include winning value only if distinct count ≥ min_distinct (default 2); empty buckets do not enter. |
| N5 | stdlib/nlq.bas:231-266 | Iterate selected tables, then vocabulary keys with that exact dotted prefix, then normalized question terms. When lowercased array has the term but original array does not, emit column/said/means/why with first original corresponding to lowered match. |
| N6 | stdlib/nlq.bas:286-372 | Defaults: budget_tokens=3000, chars_per_token=2.5, dialect=standard SQL, exemplars/notes empty. Index catalog columns in input order. Render every selected table with all its column names (empty parens for none). Append nonempty sections in order: exact-prefix vocabulary then exemplar lines, then notes matching table exactly or dotted prefix. Append two newlines and Question. System instruction names the supplied dialect. |
| N7 | stdlib/nlq.bas:374-392 | Token estimate increments integer from zero while it is less than (code-point lengths of system+user)/ratio; equivalent to nonnegative ceiling for finite ratios. If over budget raise naming estimate, budget, grounding limit, and selected count. Otherwise return full prompt, never truncate. |
| N8 | stdlib/nlq.bas:413-493 | Case-fold SQL and both grounded/extra allow names. In source order search each of insert/update/delete/drop/alter/create/truncate/grant/revoke/merge plus a space, then flag absence of select substring, then walk from-space and join-space (up to 64 occurrences each). Take immediate ASCII a–z/digit/underscore/dot prefix, ignore empty, deduplicate and emit ungrounded results in discovery order. This is only a lexical diagnostic, not a SQL parser or authorization control. |
| N9 | stdlib/nlq.bas:515-575 | Validate plan options first, ground with retrieval defaults, refuse ambiguity before empty-table check. Refusal contains ok=false/refused_because/grounding/question/key(empty)/estimated_tokens(0)/tables. Empty match is a nothing_grounded reason carrying unresolved terms. Success calls prompt with presentation options, returns ok=true/refused_because(empty)/grounding/question/system/user/estimated_tokens/tables/key. |
| N10 | stdlib/nlq.bas:591-663 | Key material: q: + original normalized terms separated by space, then sorted selected IDs and each sorted column list, then sorted selected vocabulary keys with values unchanged, then sorted synonym entries preserving value order; pipe between pieces. For each byte up to the text's code-point length, xor into 2166136261 then multiply by 16777619 modulo 2^32; print 8 lowercase hex digits. Prompt notes/exemplars/dialect/budget are not key inputs. |
| N11 | stdlib/nlq.bas:666-694 | Validate allow options then reject if plan not ok. Stringify and trim model text; if opening fence, drop through first LF if present, cut before next fence if present, trim again. Run checker with plan grounding. Preserve plan metadata; ok iff zero problems. |
| N12 | stdlib/nlq.bas:698-715 | Refused reading raises. Default value unknown and column empty. If rows present, scan keys of row zero while column remains empty (an empty key may be skipped by later key); preserve original scalar, query metadata and row count. |
| N13 | stdlib/nlq.bas:729-808 | Validate options, return unchanged copy when no catalog notes. For each absent option in synonyms, notes, derived_from, not_modelled order: collect per-object synonyms indexed by lower/singular synonym with distinct terms from bare object name; take means plus unit joined by semicolon-space; copy declared lineage; copy estate-wide not_modelled from note keyed empty string. Empty generated maps are omitted. Explicit options, even empty, take precedence. |
| N14 | stdlib/nlq.bas:811-885 | check_catalog requires record, then tables and columns in that order and both arrays. from_discovery requires both fields, iterates keyed tables and columns in order, ignores payloads; split last segment from schema prefix (and owner before last column), preserve dots and optional notes. ID concatenates schema dot and name except empty schema yields bare name. |
| N15 | stdlib/nlq.bas:894-959 | Validate catalog before ground options. Defaults limit=8, near_misses=3, synonyms empty. Refuse no terms. Index columns by ID. For each table, for each expanded term score table +3 and schema +2 in that order with evidence term/on/what. Then for each column and term score +1, preserving evidence even for repeated columns and unique column names in match order. Drop zero scores; score row order is id/score/why/columns. |
| N16 | stdlib/nlq.bas:961-1001,1427-1460,1509-1512 | Sort descending score then ascending ID. By default group only bare names differing by trailing underscore followed by digits, within complete schema. Keep first ranked sibling and collect later IDs. Select while index < limit and then first near_misses remaining. |
| N17 | stdlib/nlq.bas:1003-1021,1075-1093 | Unresolved contains only original terms with no hit anywhere before collapse and no hit via their declared alternative. Preserve expanded order. |
| N18 | stdlib/nlq.bas:1023-1034,1112-1192,1328-1343 | Same bare name among selected candidates is blocking only when their first schema segments agree after removing digits and trailing underscores (keeping at least one character) and none is named by a question term. Group once in selected order. |
| N19 | stdlib/nlq.bas:1211-1325 | derived_from must be a record. In question term then selected pair order, discover directed reachability with BFS, up to 12 edges, de-duplicate visited nodes. Unknown edge value is empty; array is list of edges, otherwise stringify singleton. Require distinct candidates both holding the term in a column. Emit one directional pair with ordered comma-separated measures; disclosure, not blocker. |
| N20 | stdlib/nlq.bas:1363-1406 | not_modelled must be an array. In declaration order lower/singularize and collect unique expanded question terms that hit nothing in the full scored list, emit one not_in_the_catalog blocker (after same-name blockers). |
| N21 | stdlib/nlq.bas:1036-1071,1461-1507 | Ground result order: tables, ambiguous, alternatives, detail, near_misses, siblings, near_detail, unresolved, terms, search. Siblings only for selected representatives with kin. Search width=all tables, matched=before collapse, limit=original value, cut=last selected score or last rank if limit exceeds count (0 if no ranked rows), cut_tied compares boundary scores only when 0<limit<count. For a nonempty rank, zero or negative limit can cause an array index refusal, fractional array indexes truncate per src/eval.c:50158-50218. |
| N22 | stdlib/nlq.bas:1410-1425,1518-1538 | check_answerable needs a record with ambiguous field, raises naming first blocker, then empty tables refusal. All option records accept unknown or nothing as empty, other non-records raise; unknown field raises with the known names in declaration order. Values are not proactively type-coerced. |

## Test seeds

| ID | Rules | Inputs and expected observations |
|---|---|---|
| V1 | N1,N2,N15–N18,N21 | Plurals, duplicate terms, direct synonym and absent term; qualified tables weighted +3/+2/+1; equal rank lexically sorted; numbered siblings under same schema, family off and near misses; present numbered same-name schemas block only if unspecified. |
| V2 | N3–N5 | Mixed row value/values, low cap, repeated strings, case variants, equal-length exemplar tie, empty sample; first case mismatch only when exact spelling absent. |
| V3 | N6–N7,N9–N12 | Account plan/interpret/settle from tests/nlq/nlq_test.bas:219-237; compare stdout records incl. key 4310a459. Assert budget refusal, optional columns/format/meaning sections, key changes with relevant selected data only, fenced and plain model text, no rows and first column. |
| V4 | N8 | Valid grounded read, extra allow and ungrounded JOIN, ordered mutation text and no-select diagnostic; check lexical problem schema, not execution. |
| V5 | N13–N14 | Bare, schema-qualified and multipart discovery IDs, ignored discovery payload, notes lifted with explicit precedence, malformed catalogs guard order. |
| V6 | N9,N17–N22 | Blank/unmatched questions, known versus declared absent term, lineage through an intermediate/cycle and pair aggregation, independent peers, ambiguity refusals and successful distinction, option labels and runtime errors. |
| V7 | N15–N21 | Native recall, second-estate and crowding tiers (`tests/run_nlq.sh:73-164,207-263`): demo 13/16 lexical (124 selected slots), 14/16 with synonyms (128 slots), bank 7/7 (40 slots), enterprise 10 without family collapse versus 12 with it. |

## Limits and error propagation

Source raises are represented as Java argument errors. Java record and array
results are immutable snapshots; an input value returned as a scalar retains
its runtime type. String operations use Java Unicode strings rather than
an arbitrary invalid UTF-8 byte representation.
Ordinary runtime type errors propagate at the operation that observes the bad
value, not as a successful empty result. Database/model/replay integrations and
trusted enforcement of read-only SQL belong to the consuming application.
Ranked/limit/by_table parameters on the source ambiguity helper do not affect
its result; the no-progress branch after a successful contains/find check and
the literal lookup miss after a preceding contains are defensive guards.
