# forensics — wave 1

## Identity, entry and layouts
`stdlib/forensics.bas:18–19` is an offline accounting signal library, not an executable. It loads only `fundamentals`. Callers pass Company Facts records or submission column frames; optional classic Altman prices are a frame of date and close, or unknown. Submission frame columns are form/filed/accession/period/items; outputs are parallel arrays. No writes, global state, or files. Source treats scored signals as indicators, not conclusions.

## Rules, calculations and branches
| ID | Lines | Condition and result |
|---|---|---|
| FOR-R01 | 22–148, 188–218, 441–492 | Missing inputs propagate unknown. Divide by zero yields unknown; comparisons return numeric 1 or 0 except missing; any unknown component makes the total unknown. Series index includes FY only, last duplicate overwrites; total-assets FY frame supplies iteration order. Prices use first exact matching date, no carry-forward. Zone returns unknown for missing, distress below lower cutoff, safe above upper, grey inclusive between. |
| FOR-R02 | 152–186 | For adjacent asset FYs (starting at second), compute mean assets (current+prior)/2 and (current net income−operating cash flow)/mean assets. Return end, prior_end, net_income, operating_cash_flow, avg_total_assets, accrual_ratio. |
| FOR-R03 | 208–339 | Beneish uses subsequent FY pairs: DSRI = current receivables/sales divided by prior; GMI = prior gross margin/current (margin uses sales−COGS); AQI = current 1−(CA+PPE)/assets over prior; SGI = current/prior sales; DEPI = prior Dep/(Dep+PPE) over current; SGAI = current SG&A/sales over prior; LVGI = current (long debt+current liabilities)/assets over prior; TATA = (NI−CFO)/assets current. Score = −4.84 + weighted sum in order DSRI/GMI/AQI/SGI/DEPI/SGAI/TATA/LVGI with .920,.528,.404,.892,.115,−.172,4.679,−.327. Flag strictly above −1.78; return each index and flag separately even when score is unknown. |
| FOR-R04 | 346–438 | Piotroski adjacent FYs: ROA>0, CFO>0, ROA rises, CFO>NI, long debt/assets falls, current ratio rises, shares do not increase, gross profit/revenue rises, revenue/assets rises. Sum nine numeric 0/1 tests if all known. |
| FOR-R05 | 499–592 | Altman on each asset FY: working capital/assets, retained earnings/assets, operating income/assets. Z'' adds book equity/liabilities with weights 6.56/3.26/6.72/1.05, cuts 1.1/2.6. Classic uses dated close×shares/liabilities and revenue/assets as X4/X5, weights 1.2/1.4/3.3/.6/1, cuts 1.81/2.99. Keep per-component unknown independently. |
| FOR-R06 | 598–639 | Adjacent FYs: emit current/prior shares, change=current−prior, share-based compensation, buybacks and net=buybacks−compensation. |
| FOR-R07 | 659–827, 921–926 | Missing optional column is empty and a short period/items cell is unknown. Five grouped passes over report order: form starts `NT `, exact 10-K/A or 10-Q/A, 8-K-prefix with 4.01, 8-K-prefix with 4.02, then 8-K-prefix 5.02 with string filed dates. Item checks split commas, trim and compare prefix (not whole token). Convert dates to civil days with Gregorian era arithmetic. For each 5.02 candidate, count itself plus every other candidate whose absolute day difference ≤ window; emit each with count≥2. Output columns kind/date/accession/period/detail. |
| FOR-R08 | 834–918 | Events and flags default to 90-day window. Flags retain submission order, then append known strictly rising positive consecutive accrual ratios (show 3 places), true Beneish flags (score rounded to 2 places), then positive NI with negative CFO−capex in ascending fiscal year order. Model flags use unknown accession and end repeated as period. |

## Precision and propagation
Source number arithmetic retains exact addition/subtraction/multiplication where representable, has inexact division, and rounds only displayed flag detail. No I/O. Short required filed/accession columns are indexed directly whenever the condition selects a row; missing optional period/items are tolerated. No internal catch.

## Test seeds
| Vector | Rules | Expected |
|---|---|---|
| FOR-V01 | R01–R04 | AAPL latest FY accrual .001458 and F-score 8; JPM's missing margin leaves unknown F-score. Boeing FY2023 M-score −2.95 and false; missing PPE leaves AQI and DEPI unknown, but DSRI still computes. |
| FOR-V02 | R05–R06 | AAPL fixture as in `examples/forensics_distress_test.out`; classic missing market price leaves X4, score and zone unknown but other ingredients intact. |
| FOR-V03 | R07–R08 | Two 5.02 filings exactly within window each report count 2, narrower window drops both; ordinary entries still appear grouped by kind. With empty facts flags equals events. |

## Risks
Civil day arithmetic does not require LocalDate validation, and item-prefix matching accepts additional suffix text. Signal order is grouped, not a final chronological sort.
