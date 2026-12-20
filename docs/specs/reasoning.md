# reasoning — wave 0

## Identity, entry contract and values

`stdlib/reasoning.bas:4-22` defines the value layer for findings, decisions, hypotheses and actions; see `tests/run_insight.sh`, `tests/run_hypothesis.sh` and `tests/run_decision.sh` for consumers. No module imports, globals, files, clocks, output or external calls. All inputs are read-only, and returned records and arrays have value semantics. The ordered field lists below are output insertion order, unless explicitly described as copying the input. Missing keys and explicit unknown share the same missing-field tests; nothing is not unknown. Validation stops on the first error in source order; the full refusal messages are the literals at the cited lines.

## Exact rules

| Rule | Source | Trigger and outcome |
|---|---|---|
| R01 | stdlib/reasoning.bas:40-67 | No-argument exports return ordered labels: nulls = siblings/siblings_permuted; comparisons = period_over_period/versus_last_year; confidence_kinds = confidence/support/assurance. |
| R02 | stdlib/reasoning.bas:74-95 | compare_confidence(kind_a,a,kind_b,b) checks both labels in parameter order before checking same kind. Bad label names the allowed labels; different labels refuse comparison because scales differ. Return exact 1 if a>b, -1 if a<b, otherwise 0, including NaN where both conditions are false. Unknown makes the condition unknown and raises; nothing or incompatible operand types can raise from ordering. No 0..1 check or unit conversion. |
| R03 | stdlib/reasoning.bas:102-140 | finding(spec) must get a record. Visit keys in encounter order: materiality belongs to decision, cause/causes require a declared test, assurance belongs to decision. Any forbidden key fails regardless of its value. Then require subject, measure, observation, search, null, strength, contributors, provenance in order. |
| R04 | stdlib/reasoning.bas:146-166 | Require search.cells and refuse <=0; require search.width, with no value constraint. Require null.kind in nulls(). No independent record type restriction on search or null beyond these reads. |
| R05 | stdlib/reasoning.bas:168-184 | Emit required fields as listed in R03; append present period, comparison, associations, hypotheses, confidence, shares_reportable, shares_withheld_because in that order. Append empty associations and then empty hypotheses if unknown. Drop other keys. |
| R06 | stdlib/reasoning.bas:201-224 | context_fields() returns objectives, thresholds, authority, approval. check_context(context,who) expects a record, refuses first key outside those four (names caller and key), and otherwise returns nothing; no keys are required and no values are checked. |
| R07 | stdlib/reasoning.bas:230-265 | decision(spec) must be a record. Refuse confidence (use assurance) or authorized/permitted (authority enforcement belongs to action) in input order. Require objective, alternatives, recommendation, expected_value, authority_required, sized_off, finding, provenance in order. |
| R08 | stdlib/reasoning.bas:273-300 | finding must be a record carrying subject and measure. sized_off must carry quantity and established; established must equal true or the refusal names the quantity. Copy all input fields in input order, including unknown extras. |
| R09 | stdlib/reasoning.bas:320-343 | hypothesis(spec) requires record, then name, predicts and discriminator in that order; missing discriminator has its own explanation. Predicts must be a record. Return name, predicts, discriminator, rationale (possibly unknown), explains:false; ignore other fields. |
| R10 | stdlib/reasoning.bas:362-384 | action(spec) requires record, then decision, context, rehearsal, authority, result, provenance. Decision must be a record and name a non-unknown finding; do not revalidate the decision or context. Copy all fields in original order. |
| R11 | stdlib/reasoning.bas:386-409 | outcome(spec) requires record, then expected, observed, measured_at. Copy those and met (which may be unknown); start controlled:false, effect:unknown. For non-unknown holdout append holdout, change controlled to true and effect to observed minus holdout. Use runtime arithmetic, not a manually rounded number. |
| R12 | stdlib/reasoning.bas:415-453 | as_evidence(act) requires record with decision and measured outcome. Refuse uncontrolled outcome with the comparison/reversion message when its controlled value compares unequal to true. Return kind:prior_action, decision (recommendation), about (measure and intervention), expected, observed, holdout, effect, met, controlled:true. No secondary validation of action subrecords. |
| R13 | stdlib/reasoning.bas:457-473 | as_observation(act) has corresponding action/outcome errors, but does not check controlled. Return kind:prior_observation, uncontrolled:true, decision, about, expected, observed, met, and the fixed caveat that this is not an effect. |
| R14 | stdlib/reasoning.bas:481-500 | provenance(spec) requires record and method, rows, parameters. Return those then assumptions (default empty array), then as_of only if not unknown. Never infer time. |
| R15 | stdlib/reasoning.bas:504-521 | provenance_complete(f) returns [provenance] immediately if provenance unknown; otherwise collect absent provenance.method/rows/parameters, then search/null/observation/measure in that exact order. Complete yields []. |

## Test vectors

| Vector | Rules | Input | Expected |
|---|---|---|---|
| R-A | R01–R02 | Every declaration, bad/mixed kinds, less/equal/greater/unordered numbers | Ordered labels; first invalid kind or mismatch; -1/0/1/0 respectively. |
| R-B | R03–R05 | Empty record; add forbidden keys; supply missing or nonpositive cells, omit width, choose bad null, then valid finding | First relevant refusal; valid output order, extras dropped, optional fields and defaults placed by source order. |
| R-C | R06–R08 | Empty context, typo; valid decision with extra, forbidden key, bad finding, missing or false established | Nothing/typo refusal; retained extras/order or first decision refusal. |
| R-D | R09–R10 | Missing discriminator, untyped predicts; action with and without a finding link | Special discriminator/predicts messages; fixed hypothesis fields; action validation and copy. |
| R-E | R11–R13 | No holdout vs exact-decimal or money holdout, no outcome, uncontrolled vs controlled outcome | Unknown effect or exact subtraction; no outcome refused; evidence vs observation records with distinct labels. |
| R-F | R14–R15 | Missing provenance, partial provenance, full provenance with or without assumptions/as_of | Ordered missing names; assumptions default; do not invent timestamp. |

## Risks and limits

`versus_forecast` is deliberately unimplemented in the source (lines 57-58). The confidence fields document different quantities, not a common probability. The library does not authorize, call or execute an intervention.

`java/src/test/resources/reasoning.stdout` is the captured stdout of `./gbasic --repl`, with `load reasoning` followed by `print` of each call shown in `ReasoningTest.sourceStdout` (using gBASIC record and decimal literals).
