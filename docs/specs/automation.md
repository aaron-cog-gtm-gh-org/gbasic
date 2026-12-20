# Automation

## Identity & role
Wave 1, `stdlib/automation.bas`; executes caller-provided business callbacks
only after a shared rehearsal and authority decision. Loads Reasoning (line 21).
Native callers include `tests/automation_test.bas` and the automation recipes.

## Entry contract
Read-only positional arguments: `would(dec,context,rehearsal)`,
`rehearsal(spec)`, `execute(dec,context,rehearsal_v,executor)`,
`assign(key,holdout_rate)`, and `observe(act,measured)`. Inputs are record
values unless stated otherwise; `executor` is a function of the Decision,
`key` is a value and `holdout_rate` a number. No globals. Each export returns
a new record or raises; no printable output directly.

## Files, keys & record layouts
No file operations in this library, though the injected callback can do I/O.
Gate requires Decision.recommendation and Context.authority.min_rehearsal_periods.
Context may include objectives, thresholds, authority and approval.
Rehearsal input: periods, fired, optional false_alarms, missed, needed_approval.
Assignment returns arm, key, why. Measurement has value, at, holdout.

## Precision, date & quirk notes
Rehearsal false-alarm rate and bucket fraction are inexact division.
Hash reads UTF-8 bytes in order, but uses the Unicode code-point count as its
loop bound. Hash arithmetic is exact integer and no
randomness or date parsing is used. Missing record fields are unknown, not
nothing. In particular, negative counts are not separately refused.

## Business rules & branches

| Rule | Source lines | Trigger and result |
|---|---|---|
| AUT-R01 | stdlib/automation.bas:28–49 | Refuse a non-record Decision or unknown recommendation. Validate Context through Reasoning, then refuse unknown authority, then unknown min_rehearsal_periods in that order. |
| AUT-R02 | stdlib/automation.bas:50–61 | Unknown replay => not allowed, needs rehearsal, never-replayed/R5 reason. Otherwise if periods is below the authority's minimum, decline with both counts in the shortfall reason. This precedes approval. |
| AUT-R03 | stdlib/automation.bas:63–77 | If authority_required equals true, decline when approval or approval.by is unknown, otherwise allow and name approver; both results need approval. Otherwise allow within delegated authority (needs none). |
| AUT-R04 | stdlib/automation.bas:84–88 | Run the gate and return would_act/needs/reason plus recommendation. No executor is accepted or run. |
| AUT-R05 | stdlib/automation.bas:94–112 | Rehearsal rejects non-record, unknown periods/fired in that order, periods below 1, then fired above periods, in that order. |
| AUT-R06 | stdlib/automation.bas:113–126 | Unknown false_alarms => unknown rate. Otherwise reject false alarms above firings; divide false alarms by periods. Return ordered periods, fired, false_alarms, missed, needed_approval, false_alarm_rate. |
| AUT-R07 | stdlib/automation.bas:133–161 | Same gate; raise prefixed refusal before calling executor. When allowed, call once with Decision first, then derive approval (default by delegated authority, at unknown). Construct Action via Reasoning: decision, context, rehearsal, authority {needed, granted_by, reason}, result and provenance {method execute/gated, rows 1, parameters {recommendation, expected_value, rehearsed_periods}, one executor-honesty assumption}. Errors constructing the record occur after the callback. |
| AUT-R08 | stdlib/automation.bas:174–191 | Reject non-number, negative rate or rate ≥1. Zero always treats with the no-learning explanation. Nonzero holds out iff hash mod 1000 divided by 1000 is strictly smaller than rate; echo the original key and the matching reason. |
| AUT-R09 | stdlib/automation.bas:207–215 | Start h=5381; update (33h+byte) mod 1000003 for each byte index below len(s), which counts Unicode code points; replace h with h XOR (h shifted left 7), then h XOR (h shifted right 11); return (2654435h+12345) mod 1000003. |
| AUT-R10 | stdlib/automation.bas:221–244 | Refuse non-record or unknown decision in Action, non-record measurement, unknown measured value; then copy Action fields. Build outcome in Reasoning from expected (decision), observed, measured_at, holdout, and met=(observed≥expected). Replace/add outcome only in returned record. |

## External calls & error propagation
Reasoning check_context at line 32 rejects extra Context keys. The callback
at line 138 propagates its failure. Action/provenance at lines 143–160 reject
required unknown fields (e.g., missing Decision.finding when creating the Action).
Outcome at lines 238–242 requires expected, observed and measured_at; it
returns controlled iff holdout is supplied and then effect=observed−holdout.
There are no catches.

## Test-vector seeds

| Vector | Rules | Inputs and exact outcomes |
|---|---|---|
| AUT-V01 | R01–R04, R07 | Restock decision at 7497, authority min 12. No rehearsal or 3 periods => rehearsal refusal even when approved. Full (12) => allow if delegated, refuse if required and absent, allow with regional director approval. Assert no callback on refusal or dry run. |
| AUT-V02 | R01, R05–R06 | Bad Decision, context typo, missing authority/minimum fail before policy. A non-record replay spec, omitted periods/fired, zero periods, 5/3 firings or 5 false alarms on 2 firings each name their own error. 1 firing/12 periods with no false alarm count yields unknown rate; −1 alarms/2 periods yields −0.5. |
| AUT-V03 | R07 | Allowed callback records result, authority, decision and context; a callback error propagates; missing finding raises after one callback. |
| AUT-V04 | R08–R09 | Rate 0 => treat; 1, negative or text => raise. Rate 0.25 with empty key => holdout, c1 and é => treat. |
| AUT-V05 | R10 | 9000 versus expected 7497 with measurement date and no holdout => met, uncontrolled. 100 with holdout 50 => not met, controlled/effect 50. Missing date rejects in Reasoning; missing Action, measurement or value each rejects in Automation. |

## Open questions, dead code & risks
No dead executable code. Gate conditions with malformed nested values use
gBASIC indexing or ordering semantics; typed policy inputs are not silently
filled. Reasoning remains the authority for its separate validations.
