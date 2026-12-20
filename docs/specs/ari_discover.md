# ari_discover — wave 1

## Identity, contract and dependencies
`stdlib/ari_discover.bas:38–40` is a print-image report discovery library. It depends on ARI; ARI does not depend on it. Sources are records with `id` and `text`; `profile_source` permits missing id (“source”) but errors on absent text. Inputs stay in memory; proposals never replace sources or mutate ARI. Options are named, validated and overlaid in order. Codepoint positions are zero-based within a line; physical lines are one-based; file byte offsets count UTF-8 bytes before normalization.

## Behavioral rules
| ID | Source | Condition and result |
|---|---|---|
| AD-R01 | 50–100, 120–264 | Options default to .80 support, .70 confidence, .15 family share, 3 variant sources, 0 holdout, depth 4, booleans false, llm nothing. Refuse nonrecord and unknown option names. Spans claim in order shared ARI money, date, digit run ≥5, signed integer, word. Reject overlaps and attach distinct losing kinds to each overlapping winner. Sort left to right, attach UTF-8 offsets and preserve date ambiguity. |
| AD-R02 | 266–384 | Empty trimmed line is BLANK; four or more rule punctuation characters, permitting internal spaces, is RULE. Otherwise signatures retain uppercase words, shape replaces them with WORD; no spans becomes OTHER. Grid splits LF, drops only the final empty element, removes form feeds from body but counts raw bytes; each feed increments page after its physical line. |
| AD-R03 | 518–745 | Form feed takes precedence for page starts. Without feeds seek tallest corroborated initial block among periods from 10 through n−2, at least two lines, cap eight offsets and favor smaller period on tie. Furniture keeps form-feed lines first, then each consecutive offset meeting shape support and literal word support; initial blank or fewer than two observed pages stops. Single page records why. |
| AD-R04 | 776–1012 | Families partition nonblank, nonfurniture by indent and shape; retain dominant words at sufficient support, otherwise TEXT. Singletons retain words. Family examples are first three line numbers. Corpus counts each signature once per source and warns about support granularity below ten sources. |
| AD-R05 | 1081–1627 | Choose a preceding compatible heading, infer names from column heading text and sanitize/deconflict. Evidence includes positional spans, shared gutters (two or more blank codepoints), separator extents and support. Use typed locators where stable, allow fixed columns only by option. Emit ARI rules, with starts tested against non-furniture, plus totals where inferable. |
| AD-R06 | 1692–1891 | Validate independently via ARI parse/trace: retain per-source failures, recursively count rows and unknown cells, pool trace character/overlap measures; zero denominator for content/collisions gives unknown. Compare actual regions against measured runs. |
| AD-R07 | 1901–2478 | Discover repeated section runs, collect literal labels, then emit corroborated anchored syntax. For multiple label alternatives allow only ASCII alphanumeric words and order longest regex first. Furniture may produce a literal page directive or explicit formfeed fallback. Anchor stability counts equal gutter layouts per source, including absent-family sources in denominator. |
| AD-R08 | 2486–2943 | Decisions must be typed records of known kind and exact named fields; variants require arrays of at least two source ids; conversion names use ARI types. Refine replays validated decisions, refusing unrecorded alternatives. Variant inference partitions incompatible grammars, tests against sources, and refuses unsubstantiated partitions. |
| AD-R09 | 2947–3428 | Withhold requested trailing sources, reject holdout covering the corpus. Consider families that meet share within a source and cross-source support, prefer largest, or return explicit no-family refusal plus nearest misses. Infer/refine make evidence and alternatives visible, validate candidate and holdout, and record region-count or fixed-column failures as questions. |
| AD-R10 | 3430–3864 | Explain accepts profiles, unexplained reports and proposals. Unexplained aggregates signature, runs, total characters and whole lines, preserving first example/source/line and sorting descending by chars; bad parses become failures. Explanation presents evidence, alternatives and literal examples. |

## Test seeds
| Vector | Rule | Expected |
|---|---|---|
| AD-V01 | R01–R02 | Multibyte prefix before money/date such that codepoint and byte offsets disagree; overlapping money and number claims; rule, blank and OTHER signatures. |
| AD-V02 | R03–R04 | Same positioned headers across form-feed pages are removed while irregular body headings remain; corpus counts shared family once per source, warnings below ten. |
| AD-V03 | R05–R07 | Two-codepoint all-space gap separates gutters, singular space stays inside; ARI parse failures must not count as successful; invalid label alternative removed. |
| AD-V04 | R08–R10 | Validate unknown decision keys and singleton variant; null corpus yields refusal; holdout or variant without evidence cannot silently produce a successful proposal; unexplained output retains coverage and first source. |

## Limits
Exact spacing and provenance are separate. Changing which sources repeat, which evidence is excluded or how a tie is broken changes the emitted spec. `minimum_confidence`, `maximum_section_depth` and `redact_examples` are accepted names but not consulted by the current source.
