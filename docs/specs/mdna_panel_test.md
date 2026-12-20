# MD&A panel witness — Wave 2

## Identity and interface
`examples/mdna_panel_test.bas:7–49` is a standalone stdout-only demo with no consumed arguments/stdin, saved artifacts or network. Imports integrated `Mdna` and `Llm`; all five model handles use injected transports. Source key `k` is literal fixture data. Tests presentation and upstream orchestration, not financial-model accuracy.

## Rules

| Rule | Source (same path) | Trigger and result |
|---|---|---|
| PANEL-01 | 11–27 | Four panelists in bull, bear, forensic, muddled order; use bullish, bearish, forensic, forensic stances. Submit fixed sections and numeric evidence: exact integer 137/119, exact decimal 0.0021 and scorecard m_score −1.78. |
| PANEL-02 | 29–39 | After header and row count, print each row as `name: ok=… candor=…`. Only ok rows add ` evasions=N read=stance_read`. Retain malformed row with false and unknown. |
| PANEL-03 | 41–48 | Display population candor variance from numeric scores only; call referee and display ok, verdict, candor, rationale and dissent in order. |
| PANEL-04 | 53–81 | All providers return status 200, empty headers, model fixture, single text part, usage 1 in/1 out, stop end_turn. Responses are literal fixture JSON from lines 63, 67, 71, 80; garbage is deliberately non-JSON even on retry at 76. |

## Outputs, errors and vectors
Panel verdict frame columns: name, candor, stance_read, evasions, citations, ok. No custom error traps; malformed panelist degrades through the upstream retry, not a local exception. Variance from 80,35,50 is 350; muddled is fourth. Referee returns lean negative/45, rationale and dissent. Native witness `GBASIC_PATH=stdlib ./gbasic examples/mdna_panel_test.bas`, exact `examples/mdna_panel_test.out`, empty stderr, status 0. Additional PANEL-04 vector counts two requests to the garbage transport, one to each other transport, in panel-first/referee-last order.
