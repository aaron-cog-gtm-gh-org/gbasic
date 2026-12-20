# fake — wave 1

## Identity and entry
`stdlib/fake.bas:19–21` loads only `dates`. Exports deterministic synthetic data from seed and row index; no CLI, real directory, files, network or persisted generator object. Seed calls overwrite the interpreter's PRNG state, but all output fields are individually reseeded before drawing. Value records and arrays are returned, not mutated through caller arguments.

## Records and precision
Customer: id, name, contact, email, country. Invoice: id, customer, on_date, lines (description, amount), total. Loan specification: id, opened, principal, rate, term. Plant result: rows plus planted (anomaly, id, index, was, now, source). Missing bracket reads are unknown. Money amounts go through two-place rounding and text before currency creation; `money.text` reads the guard digits losslessly. The random generator is ordinary deterministic SplitMix64/xoshiro256**, not cryptographic.

## Rules
| Rule | Source lines | Trigger / result |
|---|---|---|
| FAK-R01 | 28–80 | Derive seed base×1000003 + index×10007 + salt×79, draw first uniform. Inclusive integer uses lo+floor(U×(hi−lo+1)); between salt 1, pick salt 2 and nonempty, weighted salt 3. Weighted requires equal lengths and positive total, scans running sum with strict less-than, falls back to last item. |
| FAK-R02 | 83–99 | Normal approximation is sum of 12 uniforms from salts 400–411 minus 6. Lognormal refuses nonpositive median; result is median×exp(normal×sigma). |
| FAK-R03 | 110–202 | Deterministic listed given/family parts at salts 11/12; lower-case email `given.family@example.com`. Company head/tail 21/22 and domain derives from lower head. Address coheres city/region/two-digit postcode prefix (41), street number (42), name (43), type (44), suffix 100–999 (45). Phone from 31 in +1 555 01xx. |
| FAK-R04 | 207–256 | Pick date at salt 41 over inclusive civil-day span; refuse a backwards span. Business date moves Saturday back one, Sunday back two, even if that leaves the requested window. Amount rounds to two places before money.of. |
| FAK-R05 | 280–334 | Generate customers 0..n−1; independent unique name/email sets add smallest free suffix from 2 through 99999 at end of name / before @. ID C plus four-digit minimum padded index. Countries US/CA/GB have weights 70/20/10. |
| FAK-R06 | 343–365 | Require at least one customer. Pick by salt 51 and business date; draw 1–4 lines at salt 52. Each line is Item k+1 and uses generator index i×97+k, median 1800, sigma 1.1; total sums amount values, starts as zero in given currency. IDs INV + padded index; refer to customer id. |
| FAK-R07 | 390–484 | Require nonempty rows, record spec, known anomaly, positive count ≤ row count and a seed at. Defaults are total/on_date/id and empty avoid. For each j draw index with salt 61 then walk cyclically past taken entries; throw if exhausted. Return sorted selections. For just_under require threshold after sampling. |
| FAK-R08 | 486–575 | Refuse unknown target field; round-dollar step is 1000 at ≥1000, 100 at ≥100, else 10. Round ratio to whole step, enforcing a strictly positive step minimum. Just-under uses salt 62, gap limit×(.005+U×.045), floors to max(1, step/100), caps strictly below threshold and refuses a nonpositive result. Keep original amount currency. |
| FAK-R09 | 578–596 | For each chosen row move its date strictly forward to next selected Saturday or Sunday (salt 63); wrap by seven on nonpositive delta. Report before/after, no source. |
| FAK-R10 | 604–669 | Duplicate appends a copied row preserving all fields aside from ID and optional date, advanced 1–9 days (salt 64). IDs continue the final row's textual numeric-tail shape above the highest observed suffix for that prefix. Reject missing/nontext last ID or last ID with no numeric tail. Report identifies source and append index. |
| FAK-R11 | 677–698 | Sequence gap removes selected indices backwards, reports in original order, with the entire removed record as was, and unknown index/now/source. |
| FAK-R12 | 714–752 | Portfolio requires record and from/to/currency; defaults median 25000, sigma .6, rates .05–.18, terms 12/24/36/60. Refuse high below low, generate business opened, principal with index i×131, rounded quarter-point rate using salt 71 and term using salt 72. |

## Errors and test seeds
| Vector | Rules | Seed |
|---|---|---|
| FAK-V01 | R01–R04 | Compare deterministic person, company, phone and amount to sample native row; same seed and index must always repeat. Weekend-only span moves backwards. |
| FAK-V02 | R05–R06 | Generate a local customer and invoice population; IDs, valid parent references, distinct emails, and totals equal line sums. |
| FAK-V03 | R07–R11 | Plant each type into a sorted fixture; verify copied input unchanged, selected index set, duplicate ID continuation, chronological weekend, positive just-under and removed-record reporting; excluded all rows refuses, and invalid IDs refuse duplication. |
| FAK-V04 | R12 | Generate one loan with rate_low=rate_high=.05 and terms=[12]; rate/term are fixed; omission of currency and inverted range refuse. |

Errors propagate. The boundary between numeric rate/growth and Money is intentionally explicit. No written files or generated identity lookup.

Raw `lognormal` uses binary64. Java's `Math.exp` and native glibc can differ
by one last-place unit (W1-F7); `StrictMath.exp` had more differences in the
same native comparison. `amount` keeps the separate decimal Money path.
