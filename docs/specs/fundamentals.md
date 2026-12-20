# fundamentals — gBASIC parity contract

## Identity & role

Wave 0 `stdlib/fundamentals.bas` → `org.gbasic.migration.stdlib.Fundamentals`.
Companyfacts concept extraction and derived metrics. Callers include
`stdlib/forensics.bas`, `stdlib/screener.bas`, and `examples/{fundamentals_series_test,fundamentals_derived_test}.bas`.
No loads or external calls.

## Entry contract

`concepts()` lists the ordered concept names. `series(facts,concept)` and
`series_as_filed(facts,concept)` return a frame or unknown. `fcf(facts)`,
`debt(facts)`, `margins(facts)`, and `ratios(facts)` always return frames.
`compare(facts_list,metrics)` returns one row per company. All inputs are
read-only decoded records or ordered arrays; no globals or process exit codes.

## Files, keys & record layouts

No files, channels or IOLISTs. `facts.facts` contains taxonomy keys
`us-gaap` and optional `dei`; each tag has a `units` record from unit names
to row arrays. Source fields `end,start,val,fy,fp,form,accn,filed` map to
frame columns `end,start,value,fy,fp,form,accession,filed`. The
concept-to-tags literal and order are exactly `stdlib/fundamentals.bas:25–51`.
Dedup keys are typed tuples (start,end,fp); derived alignment uses the
literal concatenation `end + "|" + fp`. All derived frames begin
`end,fp,fy`; the remainder of their layout is in the rules.

## Precision, date & quirk notes

Date ordering is lexical ISO text, not date parsing. Addition/subtraction
are tagged numbers (including overflow behavior); division is the source
runtime's inexact division of numeric ratios, not Money. The first present
tag wins even if its observation array is empty. In chain order, DEI for
one tag precedes US-GAAP for the next tag. The filing-date tiebreaker is
strict; equal date and accession retain the first row. Unknown and the
literal text `unknown` are different: only missing company name uses text.

## Exhaustive business rules & branches

Ranges refer to `stdlib/fundamentals.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| FUNDAMENTALS-R01 | 24–77 | each fallback tag, US-GAAP hit / DEI hit / neither | visit chain in literal order, preferring US-GAAP within each tag | chosen tag node or unknown; `concepts` uses map key order |
| FUNDAMENTALS-R02 | 80–142 | unmapped concept or absent node, USD/shares/first other unit, mapped rows | return unknown for first two; select unit in precedence order; default absent start/fp to empty string, copy other fields | ordered normalized rows (including empty when unit has no rows) |
| FUNDAMENTALS-R03 | 148–176 | new period, later or older filing, date tie | key by full tuple; replace only if date then accession strictly greater | latest-filed winner; position of original key retained |
| FUNDAMENTALS-R04 | 189–244 | series or as-filed; unknown | sort by (end,start) before transposition; series alone dedups; pass unknown through | eight aligned columns; equal sort keys retain order |
| FUNDAMENTALS-R05 | 255–331 | absent frame, repeated period, absent lookup; unknown operands, divisor zero | empty index or last index value wins; index/lookups keyed by end|fp; +/−/÷ as requested; preserve driver row order; absent driver yields empty skeleton | unknown for missing ingredient or division by zero |
| FUNDAMENTALS-R06 | 334–356 | each operating-cash-flow period | match capex and subtract | `value`: OCF − capex or unknown |
| FUNDAMENTALS-R07 | 362–403 | each noncurrent-debt period | total = noncurrent + (current or zero); net = total − cash | `total,current,noncurrent,net`; current column remains unknown even when set to zero for total |
| FUNDAMENTALS-R08 | 406–439 | each revenue period | gross profit, operating income, and net income each divided by period revenue | `gross,operating,net` with unknown/zero rules |
| FUNDAMENTALS-R09 | 442–484 | each net-income period | EBITDA = operating income + depreciation; divide operating income by interest, current assets by liabilities, net debt by EBITDA, FCF by net income | `interest_coverage,current_ratio,net_debt_ebitda,fcf_conversion` |
| FUNDAMENTALS-R10 | 487–529 | exact FP FY, strictly newer end; metric name | latest FY selection ignoring non-FY; route fcf/net_debt/gross_margin/operating_margin/net_margin/current_ratio to their corresponding derived frame columns, others to base series | first at latest date; unknown if absent, including absent latest-year cell |
| FUNDAMENTALS-R11 | 538–555 | requested metrics and each company facts record | allocate company and metric columns; append name or literal unknown; append each latest metric in requested order | ordered peer frame; repeated metric key repeats its value in that column |

## External calls & error propagation

Only record/array, key, count, sort and numeric builtins. No traps.
Malformed companyfacts and invalid numeric values are not subject to a
recovery policy. Arithmetic uses the shared tagged number implementation.

## Test-vector seeds

| Vector | Rules | Input | Expected |
|---|---|---|---|
| FUNDAMENTALS-V01 | R01–R04 | synthetic primary tag, fallback across DEI, unit-order controls, empty unit, repeats differing by accession/date | selected unit, lexical order, strict winner and full as-filed history |
| FUNDAMENTALS-V02 | R05–R09 | one FY: OCF 20, capex 4, debt 10, no current debt, cash 2, revenue 100, gross 50, operating 10, net 8, depreciation 6, interest 2, current assets 9, current liabilities 3 | FCF 16, debt 10/unknown/10/8, margins .5/.1/.08, ratios 5/3/.5/2 |
| FUNDAMENTALS-V03 | R05–R11 | multiple FYs and a later Q; zero and missing denominators and absent company | choose latest FY only, unknown for missing metric and divisor zero, absent name is text |

## Open questions, dead code & risks

`_row_key` (179–181) is not called; `_sort_rows` uses the builtin ordering
instead. Comments describing an absent-versus-empty `fp` key distinction
(158–165) do not override the actual empty-string default (131–135).
