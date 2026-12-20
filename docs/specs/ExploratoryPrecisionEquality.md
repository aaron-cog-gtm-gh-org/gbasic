# ExploratoryPrecisionEquality — `examples/scratch/exploratory_precision_equality.bas`

## 1. Identity
| | |
|---|---|
| Source | 15 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.scratch.ExploratoryPrecisionEquality` |
| Role | Probe: dates of different precision are never `=`; `!=` between two days differs |
| Callers / callees | none / `{date}=`, `print`; runtime `GbDateTime` |
| Golden | none tracked; baseline from `./gbasic` (`baselines/scratch/exploratory_precision_equality.out`) |

## 2. Interface
Top-level script, no arguments. Globals `year_value` (`{date}= "2026"`, precision YEAR, :1), `may_value` (`"2026-05-15"`, DAY, :2), `june_value` (`"2026-06-20"`, DAY, :3).

## 3. Files
None.

## 4. Behaviour
| Line | Test | Value | Prints |
|---|---|---|---|
| :5-7 | `year_value = may_value` | false (YEAR vs DAY) | — |
| :9-11 | `year_value = june_value` | false | — |
| :13-15 | `may_value != june_value` | true | `may differs from june` |

Observed sub-cases (oracle run, recorded in the earlier probe): `{date}"2026" = {date}"2026-01-01"` false, `!=` true; same text and precision is `=`.

## 5. gBASIC semantics
- `x{date}= "text"` takes its precision from the text: `YYYY` YEAR, `YYYY-MM` MONTH, `YYYY-MM-DD` DAY. A year is not equal to any day inside it, even its first day.
- `=` on dates compares moment AND precision (`GbDateTime.equals`).

## 6. Errors
Invalid date text raises (Java `GbError("invalid date: <text>")`; the interpreter's message text was not reproduced — open risk).

## 7. Test vectors
| ID | Case | Expect |
|---|---|---|
| EPE-V01 | program | `may differs from june` only |
| EPE-R01 | year vs its 1 Jan; same day twice; MONTH parse; bad text | false; true; MONTH; raises |

## 8. Risks
- Only the three precisions the source and its siblings use are parsed; time-of-day `{date}=` texts are out of scope for this program.
