# 03 — What to do

## Identity and contract
Wave 3-02 standalone `examples/automation_lab/03_what_to_do.bas:1–15`. No arguments, interactive input, files, global configuration or external action. “ACT” is only text: the example does not spend or request approval. No layouts, explicit exit or error traps.

## Rules
Line numbers refer to `examples/automation_lab/03_what_to_do.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 03-R1 | 116–145 | Generate identical seed-4242/planted data to 02 (same order, double index increments, 0.55 multiplier), then Frame and Insight with the same ordered dimensions and comparison/null. Rows are region/store/category strings, integer period, binary64 revenue. |
| 03-R2 | 15–25,108–114 | Print aggregate change and shares_reportable, joined strength leader and first contributor change and clears verdict. `usd` is simply string(round(x,0)), not Money, currency formatting, or conversion. |
| 03-R3 | 27–41,92–106 | Exact cost 15000, decimal recovery 0.6. For each of aggregate loss and first contributor loss compute benefit=0−loss×recovery, EV=benefit−cost; print loss, benefit, negative cost and EV; ACT iff EV strictly positive; zero is DO NOT ACT. |
| 03-R4 | 43–81,84–90 | Ordered option records name/cost/benefit: do nothing 0/0; send a regional manager 2000/3000; restock and promote 15000/22497. Qualify at cost ≤5000; tag accordingly and independently update highest EV and highest within authority from −999999999 using strict greater, retaining first on ties. Pad names to 26 and EV to 8 by appending spaces; print both winners separately. |

## Calls, precision and vectors
`stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`; no request to the decision library. Source exact integers and decimal recovery remain tagged; any arithmetic with inexact revenue remains binary64. Print LF and preserve left padding. Native always emits a shadowing warning [2102] at `examples/automation_lab/03_what_to_do.bas:92:1` on stderr: local `weigh` shadows `insight.weigh`. The warning does not affect the zero exit status. Helper-only overflow probes fall back to binary64, emitting [2112] once per site; on Linux/x86-64 the out-of-range binary64 display in `usd` renders the signed-cast sentinel, but the decision tests the original EV.

| Vector | Rules | Oracle |
|---|---|---|
| 03-V1 | R1–R4 | Same-stem .out: aggregate not established and DO NOT ACT, cell established and ACT, manager within authority, restock overall. |
| 03-V2 | R3 | Exact loss −25000, cost 15000 and recovery .6 give zero EV and DO NOT ACT (strict branch); −25001 crosses the branch. |
| 03-V3 | R3 | Exact loss 9223372036854775807 × recovery 2 warns at 93:22. Exact signed-boundary subtractions probe 93:15, 94:16 and 98:41; out-of-range display does not determine the verdict. |
