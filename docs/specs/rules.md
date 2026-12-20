# rules

## Identity and contract

Wave 0, batch `wave-0-16-stdlib-utilities`. `stdlib/rules.bas:4-64` defines
typed negotiated rules as data; `tests/rules_test.bas:39-104` uses a capped
service payment and `tests/rules_agreement.bas` generates differential cases.
There is no I/O, source interpreter, external name resolution, watcher
registration, global environment lookup, exchange-rate lookup, or dynamic
function dispatch. All external input is passed by the caller; inputs are
read-only, with value semantics for authored data. Returned records preserve
field order. The Java evaluator keeps its accumulators local to each call.

| Exports (positional arguments) | Ordered return contract | Source |
|---|---|---|
| max_depth(), max_nodes(), max_calls(), operators(), registry() | 100, 20000, 5000; allowed spellings; ordered descriptors key/least/most/kinds/template | stdlib/rules.bas:71-156 |
| val(value), bind(name, declared, label=""), target_of(name), op_of(op,args), if_of(cond,then,otherwise), call_of(fn,args) | record with kind value/binding/target/op/if/call, then the fields of its constructor in order; blank label uses name | stdlib/rules.bas:160-191 |
| rule_of(id,target,condition,replacement,meta), always(), stack_of(initial,rules) | record in argument order; nothing; ordered record of initial target map and override array | stdlib/rules.bas:202-215 |
| target_order(stack) | ok/order/cycle | stdlib/rules.bas:769-809 |
| evaluate(stack,ctx,want_trace=false), evaluate_compiled(compiled,ctx,want_trace=false) | ok/targets/reads/unresolved/errors/waiting/trace/nodes/calls | stdlib/rules.bas:821-838,888-938,988-1020 |
| condense(stack), expand(compiled,mode) | expressions/order/cyclic/cycle/dependencies/source/version/ok/message; ok/claims_source/stack/[message] | stdlib/rules.bas:957-1063 |
| dependencies(compiled), validate(stack) | bindings/declared/calls/targets; ok/problems | stdlib/rules.bas:1069-1196 |
| render(expr), render_stack(stack), explain_decision(result,target) | expression text, newline-separated stack text, ok/lines/applied/state/message | stdlib/rules.bas:1412-1593 |

Cell order is state/value/absence/missing/message/where. Absent and error
cells both carry unknown in value; absence distinguishes literal or contextual
nothing from unknown. Arbitrary metadata is retained but not interpreted.
Trace order is rule/target/where/applied/state/value. Error order is
target/rule/where/message. Problem order is
problem/rule/target/where/found/wanted/spelling/remedy/message.

## Branch and error map

| ID | Source | Trigger and result |
|---|---|---|
| R1 | stdlib/rules.bas:98-156 | Unary neg/not/is unknown/is nothing; all other registered ops binary. Negated comparison spelling stays intact and negates the positive comparison (not its opposite ordering relation). Registry order min/max (1–32, orderable), abs (1, number), round (1–2, number). |
| R2 | stdlib/rules.bas:221-357; src/eval.c:7771-7853,48685-48703,49662-49737 | Missing lists union in first-seen order; unknown dominates nothing. Host operation errors are caught, cleared and returned as error cells at op/call site. Whitelist dispatch only; its metadata is for validation, not runtime arity enforcement. Number arithmetic uses exact integers/decimals when possible, with warning 2112 on the source's exactness fallback; division is binary. Equality with numeric text remains false and warns (2122). Money uses checked guard units and fixed-point rounding. |
| R3 | stdlib/rules.bas:359-433,935-936,1017-1018 | Depth >100 is rejected. The written node increment and >20000 guard do not accumulate: the assignment to the array parameter detaches it, so other visits see zero and returned nodes stay zero. Scalar node or missing kind yields shape error. Value missing payload is unknown; function values refuse. Binding reads only context, not declared type, reports binding identity for absent values; target reads previously materialized cell else target error. If propagates absent/error condition, rejects nonboolean and evaluates only chosen branch. |
| R4 | stdlib/rules.bas:434-468,935-936,1017-1018 | The written call increment and >5000 guard likewise do not accumulate and returned calls stay zero. Refuse unregistered before arguments. Walk arguments left-to-right; first error wins, otherwise union absence or invoke whitelist. |
| R5 | stdlib/rules.bas:488-585 | Op reads argument array before checking spelling then arity. Absence tests return booleans except operand error; not requires boolean, neg delegates. AND/OR require boolean provided operands, short-circuit on determining left value, otherwise evaluate right even after absence; determining right masks absence, errors do not. |
| R6 | stdlib/rules.bas:586-665 | Binary errors propagate left-first; evaluate right after absent left, merge absences before host operation. Membership evaluates both, prioritizes right absence/non-array before checking absent subject; empty array determines result even with absent subject. Scan elements in order, return match or host error immediately; absent elements make a miss absent, unknown dominates, with no new missing binding names. |
| R7 | stdlib/rules.bas:669-753,1087-1110 | Flatten initials in key order then each rule’s non-nothing condition and replacement. Missing rule fields skipped during flattening, default id `rule N` and target blank. Reference walks descend all conditional branches and ordered arg arrays, at most depth 100; collect unique binding/target/call names by encounter. Declaration walk uses retained source, includes overwritten expressions, last declaration wins. |
| R8 | stdlib/rules.bas:769-809 | Repeatedly move a batch of ready initial target names in insertion order. Self or pending dependencies block; undeclared dependencies do not block. No progress returns all pending (including dependents of cycles), retaining completed order. All authored overrides contribute dependencies even if later folded out. |
| R9 | stdlib/rules.bas:812-880 | Refuse nonrecord stack, missing/mistyped initial or rules, nonrecord entries, missing target/replacement then id, in that order. Assemble cells including cycle cells first; errors set ok=false, absences only append unresolved/waiting. Missing fields not covered by shape guard may still raise at their field read. |
| R10 | stdlib/rules.bas:888-938 | Evaluate initial then matching overrides in authored order. Only literal nothing condition is unconditional; otherwise condition error/absence overwrites prior cell, nonboolean sets condition error, true evaluates replacement, false keeps previous cell. Trace initial/unconditional as applied with resulting state; conditional entries carry condition state and resulting value. Record only final cell (rule field in errors is blank). |
| R11 | stdlib/rules.bas:957-1019 | Condense from initial, wrap each conditional as IF over previous expression, replace entirely on unconditional. Preserve original dependency order/cycles, compute own refs after folding, retain source/version=1; malformed stack yields structured refusal. Compiled evaluation checks mandatory fields then optional ok; creates cycle cells, walks compiled order with compiled dependency map and one optional trace per target. No normalization of literal true/false. |
| R12 | stdlib/rules.bas:1029-1085 | Source expansion needs retained record and claims source. Equivalent peels otherwise branch up to depth guard and recreates innermost-first rules named generated-T-N (global index, generated metadata), never claims authorship. Invalid mode/refused source return nothing. Dependency report unions compiled binding/call names and per-target target refs; declared types come from source. |
| R13 | stdlib/rules.bas:1130-1235 | Validator returns early for nonrecord/no initial/no rules, accumulates empty initial warning and then per-rule shape/duplicate/unknown-target diagnostics. Then inspect expressions and literal/arithmetic rule condition types and append cycle last. Message is problem name plus optional found, wanted and remedy. |
| R14 | stdlib/rules.bas:1237-1404 | Depth/nonrecord/no-kind errors; refuse function literals; require binding name/declaration and known target; visit conditional fields in cond/then/otherwise order with missing-field diagnostics. Unknown call/op stops its subtree; known call/op checks args and arity then traverses. For binary literal pairs exempt missing values, equality and membership; cross-currency money gets currency diagnostic, otherwise different types get type diagnostic. Remedy special cases for common foreign spellings; call suggestions use first registered prefix matching first two characters. |
| R15 | stdlib/rules.bas:1412-1484 | Render >100 as ellipsis, malformed/unknown kind as ?. Literal strings get quotes (not escaping); arrays quote string elements and join with comma-space, other values use gBASIC display; binding uses label, target name, calls use parentheses, conditional IF/THEN/ELSE, unary syntax and uppercase logical/membership words; retain all other op spellings. Stack lists ordered initials then original overrides and rule IDs. |
| R16 | stdlib/rules.bas:1496-1593 | Missing target before no-trace refusal. Read stored trace and reads only; walk dependencies before target, skipping repeats/self and bounding depth. Report agreed value when touched, each override's observed applied/absent/error/no match, then final statement with dependencies or rule outcome. Report absent waiting names if any, error reason, and join lines with a space. |

## Parity seeds and limits

| Seed | Rules | Inputs → observations |
|---|---|---|
| Contract | R2–R4,R7–R12,R15–R16 | `tests/rules_test.bas:39-104`: 800 USD at .80 yields gross 640; cap/payment 500 before and 600 after amendment; authored trace applied IDs and compiled rendered cap are compared to source. |
| Missing | R2–R6,R9–R10 | Unknown and nothing both carry unknown value but distinct absence kinds; unknown AND false, unknown OR true, missing subject IN empty, match alongside missing elements; promoted absence and left-first error order. |
| Arithmetic | R1–R2,R5–R6,R14 | Decimal 0.1+0.2, checked integer overflow, division by zero, NaN !> vs <=, mixed currencies, valid scale and abs/round. |
| Authorship | R7–R16 | False branch read appears statically; two-target cycle plus independent target; always override cuts old expression while source mode retains it; equivalent mode synthesizes IDs, trace-free explanation refuses. |
| Validation | R3–R4,R9,R13–R14 | Plain node, missing kind, malformed stack/rule, duplicate ID, bad call/op/arity, literal and arithmetic nonboolean conditions, depths 100 and 101, and a broad expression exceeding the nominal call/node limit without tripping it. |

Host value types outside the migration runtime (native connections, watchers,
etc.) are not recreated. The source deliberately uses different traversals for
authored and compiled evaluation; traces and dead-branch observations
are not promised identical. The measured zero counters contradict the comments
about shared state (`stdlib/rules.bas:352-357`); the Java port preserves the
observable result, not the intended limits. No recovery of original clauses is attempted from
an equivalent expansion.
