# credit

## 1. Identity & Role

- **Source:** [`stdlib/credit.bas`](../../stdlib/credit.bas) (lines 1–569)
- **Target Java class:** `org.gbasic.migration.stdlib.Credit`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`)
- **Domain:** Portfolio credit analytics over a loan status table: delinquency bucketing (`mba`/`ots`), table validation, state migration matrices with explicit attrition (`unobserved`), roll rates, cumulative vintage curves (`original`/`outstanding` bases, `month`/`quarter`/`year` cohorts), gross/net charge-off & recovery accounting, and the `lending` bridge (`observe`).
- **Callers:** `tests/credit_test.bas`, `tests/run_credit.sh`, downstream portfolio analytics programs.
- **Callees:** `stdlib/dates.bas` (`dates.between`) → `org.gbasic.migration.stdlib.Dates`; `stdlib/lending.bas` (`lending.schedule`, `lending.apply`) → `org.gbasic.migration.stdlib.Lending`.

## 2. Entry Contract

Exported library functions:
1. `methods()` (`54–56`) → `["mba", "ots"]`
2. `buckets()` (`58–61`) → `["current", "dpd_30", "dpd_60", "dpd_90", "dpd_120_plus", "paid_off", "charged_off"]`
3. `absorbing()` (`65–67`) → `["paid_off", "charged_off"]`
4. `bucket(unpaid, as_of, method)` (`77–102`) → delinquency bucket name (`String`)
5. `check(table)` (`121–150`) → validates status table rows and returns row count (`GbNumber` exact integer)
6. `migration(table, from_date, to_date)` (`157–217`) → count matrix & attrition record
7. `roll_rates(table, from_date, to_date)` (`224–247`) → rate matrix & attrition share record
8. `vintage(table, spec)` (`277–396`) → cumulative ever-bad cohort curves record
9. `losses(table, spec)` (`428–492`) → gross/recoveries/net charge-off record by cohort
10. `observe(book, dates_list, method)` (`506–567`) → builds status table from `lending` loan entries

Internal helpers: `_is_absorbing(b)` (`69–71`), `_ladder(days)` (`104–115`), `_snapshot(table, on_date)` (`253–261`), `_cohort_label(d, grain)` (`398–409`), `_pad2(n)` (`411–416`).

## 3. Files, Keys & Record Layouts

No file I/O. Pure in-memory records and lists:
- **Status table row (`16`, `131–140`, `442`, `453`, `562–563`):** `{ id: Object, opened: GbDateTime, as_of: GbDateTime, status: String, balance?: Money, recovery?: Money }`.
- **`migration` result (`214–216`):** `{ from: GbDateTime, to: GbDateTime, buckets: List<String>, counts: Map<String, Map<String, GbNumber>>, starting: Map<String, GbNumber>, unobserved: Map<String, GbNumber>, observed: GbNumber, entered: GbNumber, total: GbNumber }`.
- **`roll_rates` result (`245–246`):** `{ from: GbDateTime, to: GbDateTime, buckets: List<String>, rates: Map<String, Map<String, Object>>, unobserved: Map<String, Object>, starting: Map<String, GbNumber> }` where empty-bucket entries are `GbPrint.Missing.UNKNOWN` and non-empty entries are binary64 `GbNumber` (`count / n`).
- **`vintage` spec (`276`, `282–303`):** `{ bad?: List<String>, basis: "original"|"outstanding", cohort_by?: "month"|"quarter"|"year" }`.
- **`vintage` result (`395`):** `{ cohorts: List<String>, basis: String, bad: List<Object>, series: Map<String, List<Map<String, Object>>> }`, each point `{ age: GbNumber, cohort_size: GbNumber, at_risk: GbNumber, bad: GbNumber, rate: GbNumber|UNKNOWN }`.
- **`losses` spec (`430–433`):** optional record `{ cohort_by?: "month"|"quarter"|"year" }` (non-record or missing `cohort_by` defaults to `"month"`).
- **`losses` result (`490–491`):** `{ cohorts: List<String>, by_cohort: Map<String, Map<String, Object>>, count: GbNumber }`, each cohort slot `{ cohort: String, count: GbNumber, gross: Money, recoveries: Money, net: Money }`.
- **`observe` entry (`500`, `515–523`):** `{ id: Object, loan: Map<String, Object>, events?: List<Map<String, Object>> }`.

## 4. Precision, Date & Quirk Notes

- **Numbers:**
  - Counts (`due`, `checked`, `starting[b]`, `unobserved[b]`, `counts[b][c]`, `moved`, `entered`, `total`, `age`, `size[c]`, `bad_n`, `on_book`, `slot.count`, `total_n`) are exact integers (`GbNumber.integer`).
  - Divisions in `roll_rates` (`m.counts[b][c] / n`, `235`; `m.unobserved[b] / n`, `242`) and `vintage` (`bad_n / denominator`, `388`) are gBASIC non-Money `/` → IEEE 754 binary64 (`GbNumber.inexact`).
  - `months_per = 12 / l.periods_per_year` (`524`) is binary64 division checked against `floor(months_per)` (`525`).
- **Money:** `losses` and `observe` use exact `Money` arithmetic (`r * 0`, `prior + r`, `slot.gross + gross[id]`, `slot.gross - slot.recoveries`, `st.paid_principal + st.paid_interest + st.paid_fees`, `cumulative + sched[k].payment`, `st.balance <= zero`) without `double` conversion.
- **Dates:**
  - `bucket` (`101`) uses `dates.between(oldest, as_of, "days")`.
  - `vintage` (`313`) uses `dates.between(row["opened"], row["as_of"], "months")` and refuses `age < 0`.
  - `observe` (`553`) computes `due_on = l.opened + (1 month) * ((k + 1) * months_per)` (calendar month addition).
- **Unknown vs zero:**
  - Empty starting buckets in `roll_rates` (`232–233`, `239–240`) and `denominator == 0` in `vintage` (`386–389`) report `GbPrint.Missing.UNKNOWN`, never `0`.
- **Quirk in `losses` (`440`, `408`):** `_cohort_label` is shared with `vintage`, so an invalid `cohort_by` passed to `losses` emits `"credit.vintage: cohort_by must be month, quarter or year"` at `stdlib/credit.bas:408:9`. Also, if `spec` is not a record, `losses` silently defaults `grain = "month"` (`431`).
- **Quirk in `check` (`141`):** Duplicate detection keys on `string(row["id"]) + "@" + string(row["as_of"])`.
- **Quirk in `vintage` (`378`):** `on_book` counts a loan if `is_bad or (not is_unknown(a) and a >= age)` so a delinquent loan is counted once in `at_risk`, never twice.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `CR-R01` | `54–71` | `methods()`, `buckets()`, `absorbing()`, `_is_absorbing(b)` | Return constant lists (`2`, `7`, `2` elements) and membership check. | Exact lists / boolean. |
| `CR-R02` | `77–115` | `bucket(unpaid, as_of, method)` & `_ladder(days)` | Refuse invalid `method` (`79:13`, code 2000) or non-array `unpaid` (`83:13`, code 2000). Count `d <= as_of` and track `oldest` (wrong date types fail at `88:18`, code 1003). If `due == 0`, return `"current"`. If `"mba"`, `_ladder(due * 30)`; if `"ots"`, `_ladder(dates.between(oldest, as_of, "days"))`. Ladder: `>=120 → dpd_120_plus`, `>=90 → dpd_90`, `>=60 → dpd_60`, `>=30 → dpd_30`, else `current`. | Bucket string or located error. |
| `CR-R03` | `121–150` | `check(table)` | Refuse non-array `table` (`123:13`). For `i = 0..n-1`: refuse non-record row (`129:17`), missing any of `id`/`opened`/`as_of`/`status` (`133:21`), unknown bucket status (`137:17`), duplicate `id@as_of` (`143:17`). | Row count (`GbNumber.integer`) or located error (code 2000). |
| `CR-R04` | `157–217`, `253–261` | `migration(table, from_date, to_date)` & `_snapshot` | Calls `check(table)`. Refuses `from_date >= to_date` (`160:13`), empty `at_from` (`165:13`), empty `at_to` (`169:13`). Initializes 7×7 zero matrix, `starting`, `unobserved`. For each `id` in `at_from`: increments `starting[was]`; if absent in `at_to`, increments `unobserved[was]`; else refuses absorbing state leaving itself (`193:21`), increments `counts[was][now]` and `moved`. Counts `entered` (`id` in `at_to` not in `at_from`). | Migration record `{ from, to, buckets, counts, starting, unobserved, observed, entered, total }`. |
| `CR-R05` | `224–247` | `roll_rates(table, from_date, to_date)` | Calls `migration(...)`. For each bucket `b` with `n = starting[b]`: if `n == 0`, sets `rates[b][c] = unknown` and `unobserved[b] = unknown`; else divides `counts[b][c] / n` and `unobserved[b] / n` (binary64). | Roll-rates record `{ from, to, buckets, rates, unobserved, starting }`. |
| `CR-R06` | `277–303` | `vintage(table, spec)` validation | Calls `check(table)`. Refuses non-record `spec` (`280:13`). Defaults `bad = ["dpd_90", "dpd_120_plus", "charged_off"]`; iterates `bad` (non-array fails at `286:9`, code 1003) and refuses non-bucket (`288:17`). Refuses missing `basis` (`293:13`) or `basis` not in `{"original", "outstanding"}` (`298:13`). Defaults `grain = "month"`. | Validated parameters or located error. |
| `CR-R07` | `307–396`, `398–416` | `vintage` two-pass aggregation & `_cohort_label` | Pass 1: computes `age = dates.between(opened, as_of, "months")`, refuses `age < 0` (`315:17`); computes `_cohort_label(opened, grain)` (refuses unknown grain at `408:9`); tracks `cohort_of[id]`, `top_age[c]`, earliest `first_bad[id]`, latest non-absorbing `alive[id]`. Pass 2: groups `members[c]` and `size[c]`, sorts `labels`, builds triangle `age = 0..top_age[c]` computing `bad_n`, `on_book` (`is_bad or alive >= age`), `denominator` (`size[c]` or `on_book`), `rate = bad_n / denominator` (or `unknown` if `denominator == 0`). | `{ cohorts, basis, bad, series }`. |
| `CR-R08` | `428–492` | `losses(table, spec)` | Calls `check(table)`. Extracts `grain` (`"month"` default if `spec` non-record or `cohort_by` unknown). Pass 1: records `cohort_of[id] = _cohort_label(opened, grain)` (`408:9` on bad grain); on first `status == "charged_off"` per loan, requires `balance` is `Money` (`444:21`), records `wrote_off[id] = as_of` and `gross[id] = balance`. Pass 2: for each row with `recovery != unknown`, requires `recovery` is `Money` (`456:21`) and `as_of > wrote_off[id]` (`460:21`), accumulates `recovered[id]`. Aggregates `by_cohort[c]` with `count`, `gross`, `recoveries`, `net = gross - recoveries`. | `{ cohorts: sort(keys(by_cohort)), by_cohort, count: total_n }`. |
| `CR-R09` | `506–567` | `observe(book, dates_list, method)` | Refuses non-array or empty `book` (`508:13`), invalid `method` (`511:13`). For each `item` in `book`: indexes `id` and `loan` (non-record fails at `515:22`, code 1003), refuses missing `id`/`loan` (`518:17`), defaults `events = []`, computes `months_per = 12 / l.periods_per_year` and refuses non-integer (`526:17`). Calls `lending.schedule(l)`. For each `on_date` in `dates_list` (non-array fails at `532:13`, code 1003): skips `on_date < l.opened`, filters `e["on"] <= on_date`, calls `lending.apply(l, so_far, false)`, collects unpaid `due_on = l.opened + (1 month) * ((k+1) * months_per)` where `due_on <= on_date and cumulative > paid`, computes `status = bucket(unpaid, on_date, method)` (or `"paid_off"` if `st.balance <= zero`), appends status row. | Status table `List<Map<String, Object>>`. |

## 6. External Calls & Error Propagation

- Calls `Dates.between`, `Lending.schedule`, `Lending.apply`.
- All native diagnostic codes, lines, and columns were verified via direct native `./gbasic` probe against `stdlib/credit.bas`:
  - `code=2000` (`explicit error`): `79:13`, `83:13`, `123:13`, `129:17`, `133:21`, `137:17`, `143:17`, `160:13`, `165:13`, `169:13`, `193:21`, `280:13`, `288:17`, `293:13`, `298:13`, `315:17`, `408:9`, `444:21`, `456:21`, `460:21`, `508:13`, `511:13`, `518:17`, `526:17`.
  - `code=1003` (runtime type/indexing): `88:18` (date comparison), `286:9` (non-array `bad`), `515:22` (non-record `item`), `532:13` (non-array `dates_list`).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `CR-V01` | `CR-R01`–`CR-R09` | Full port of `tests/credit_test.bas` (60-loan 3-cohort portfolio with `fake.portfolio`/`fake.sample`, 4 planted bad, 4 prepayments, silent accounts, MBA vs OTS, original vs outstanding vintage, charge-off & recoveries). | All 50 checks pass with 0 mismatches, matching `./tests/run_credit.sh`. |
| `CR-V02` | `CR-R02`–`CR-R09` | All 40 native diagnostic/refusal cases probed against `stdlib/credit.bas` (wrong types, missing fields, bad buckets, duplicate rows, absorbing state roll, empty migration dates, invalid `basis`/`cohort_by`, recovery before charge-off, non-monthly `periods_per_year`). | Exact `code`, `source`, `line`, `column`, and `message` match native `./gbasic`. |
| `CR-V03` | `CR-R09` | Reproducibility fixture from `tests/run_credit.sh` (`fake.portfolio(101, 12, ...)` observed over 16 months with `"mba"`). | All 168 output lines byte-identical to native `./gbasic`. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–33`, `39–53`, `63–64`, `73–76`, `117–120`, `152–156`, `203–207`, `219–223`, `249–251`, `263–276`, `305–306`, `320–325`, `343`, `371–376`, `418–427`, `494–505`, `533–537` are comments. No dead code, no open questions.
