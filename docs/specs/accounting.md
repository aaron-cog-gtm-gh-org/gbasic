# accounting — gBASIC parity contract

## Identity & role

Wave 0, `stdlib/accounting.bas` → `org.gbasic.migration.stdlib.Accounting`.
Double-entry ledger used by the accounting cookbook, `stdlib/lending.bas`,
the lending cookbook ledger recipe, and the accounting/fake/lending test
drivers. No imports; money and dates are built-in types.

## Entry contract

| Export | Positional parameters, all read-only | Return |
|---|---|---|
| `normal_side` | account kind | side string |
| `chart` | array of account records | ordered record by code |
| `entry` | chart, datetime, arbitrary memo, array of debit/credit records | normalized entry |
| `ledger` | none | empty ledger |
| `post` | ledger, entry | new ledger, not an edit of its argument |
| `balances` | ledger, datetime or nothing | ordered record account → signed money |
| `trial_balance` | ledger | rows, debits, credits, balanced |
| `balance_sheet` | chart, ledger, datetime or nothing | assets, liabilities, equity, earnings, balanced |
| `income_statement` | chart, ledger, start datetime, finish datetime | revenue, expenses, net |
| `close` | chart, ledger, through datetime, equity code | new ledger |

No global session state or program exit codes. Missing record keys are unknown;
an explicitly supplied nothing is not the same as a missing line side.

## Files, keys & record layouts

No files/channels or IOLISTs. Chart rows hold `code,name,kind,side`; entry
rows hold `account,amount,currency,side` (75–112); entries hold
`date,memo,lines` (157); ledgers hold `entries,closed_through` (162–178).
Trial rows hold `account,debit,credit` (232). Accounts and currencies are
record keys, not database keys.

## Precision, date & quirk notes

Money is exact checked fixed-point; no currency conversion. Only sums within
the same money unit are defined. Comparison and error display are separate:
errors show the displayed minor digits, not the transfer digits. Date bounds
are inclusive. A supplied negative debit is accepted and remains negative
(107–112); a negative credit is negated. Closing with zero net still appends a
zero debit to equity (338–342), not an omitted line. Note that a multi-currency
entry can post even though reports using a single ledger-wide zero may refuse.

## Exhaustive business rules & branches

All ranges below refer to `stdlib/accounting.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Result |
|---|---|---|---|---|
| ACCOUNTING-R01 | 24–40 | asset/expense; liability/equity/revenue; other | classify kind | debit; credit; `accounting: unknown account kind '…'` |
| ACCOUNTING-R02 | 44–71 | not a nonempty array; non-record row; invalid code; invalid name; invalid kind; duplicate | validate in precisely that order; otherwise write normalized row | `accounting.chart expects a non-empty array of accounts`; `accounting.chart expects every account to be a record`; `accounting.chart: every account needs a non-empty code`; `accounting.chart: account CODE needs a name`; `accounting.chart: account CODE needs a kind of asset, liability, equity, revenue or expense`; `accounting.chart: duplicate account code CODE`; otherwise insertion-ordered chart |
| ACCOUNTING-R03 | 79–120 | non-record; missing account; uncharted account; both sides; neither side; non-money | validate in order using one-based display index; debit stays signed as given, credit multiplies by −1 | errors start `accounting.entry: line N` then `must be a record`, `has no account`, `names account CODE, which is not in the chart`, `has both a debit and a credit`, `has neither a debit nor a credit`, `needs a money amount`; otherwise normalized line |
| ACCOUNTING-R04 | 124–158 | invalid date; fewer than two lines/non-array; nonzero currency sum | check date, check array size, normalize all lines, then accumulate signed totals from currency-specific zeros in arrival order | `accounting.entry expects a date`, `accounting.entry expects at least two lines`, `accounting.entry does not balance in CODE: debits minus credits is AMOUNT`; otherwise preserve date/memo and normalized order |
| ACCOUNTING-R05 | 162–179 | create; invalid ledger; invalid entry; dated at/before seal; otherwise post | start with nothing seal; validate record plus required field; append locally | errors `accounting.post expects a ledger from accounting.ledger()`, `accounting.post expects an entry from accounting.entry()`, or `accounting.post: the period through DATE is closed; an entry dated DATE cannot be added`; otherwise new ledger |
| ACCOUNTING-R06 | 185–209 | empty ledger for _zero; undated or eligible entry; first/subsequent account | report zero borrowed from first line; walk entries in order, skipping later dates, and sum starting from each line currency | `accounting: an empty ledger has nothing to report` from _zero, ordered balances otherwise (including zero accounts) |
| ACCOUNTING-R07 | 214–236 | each sorted account balance positive / negative / zero | assign debit, negated credit, or two zeros; total active sides | sorted rows, debit/credit totals, equality flag |
| ACCOUNTING-R08 | 241–273 | unknown account, other kind, debit-normal or credit-normal | ignore first two, add debit-normal balances and subtract credit-normal balances; earnings = revenue − expenses | sheet with assets = liabilities + equity + earnings flag |
| ACCOUNTING-R09 | 276–293 | entries inside inclusive window or no entries inside | filter entries, report zero if window empty; otherwise sum revenue and expense and subtract | revenue, expenses, net |
| ACCOUNTING-R10 | 303–317 | empty ledger; uncharted target; non-equity target; through at/before seal | get zero first, then inspect equity and seal | R06 error or `accounting.close: CODE is not in the chart`, `accounting.close: CODE is of kind KIND, not equity`, `accounting.close: the period through DATE is already closed` |
| ACCOUNTING-R11 | 319–345 | sorted revenue/expense balances; skip unknown, other kinds, zero amounts; no closing lines; net positive / otherwise | flip sign of each eligible nonzero balance, net = net − balance; credit positive net to equity or debit negated net; validate entry, append and seal | `accounting.close: nothing to close in that period` or new ledger with memo `Closing entry` |

## External calls & error propagation

No external program calls or error traps. Builtins supply record/array
operations, type/missing tests, sorting, money currency and string rendering.
Ordering and arithmetic errors propagate to the caller, as do explicit
`error` statements; the fixtures choose whether to trap them.

## Test-vector seeds

| Vector | Rules | Input | Expected |
|---|---|---|---|
| ACCOUNTING-V01 | R01,R02,R04,R05 | cookbook 01 first entries | exact `examples/accounting_cookbook/01_first_entries.out` |
| ACCOUNTING-V02 | R01,R02 | classify all kinds, then empty list, non-record, empty code, absent name/kind, duplicate A | sides and ordered R02 errors |
| ACCOUNTING-V03 | R03,R04 | malformed lines, invalid date, short lines, negative debit/credit, balanced two-currency entry, unequal USD/EUR lines | exact line errors; −2 debit/+2 credit stay signed; four balanced lines accepted; USD residual refused |
| ACCOUNTING-V04 | R05–R09 | 50 capital + 10 revenue + 4 expense + 3 liability, latter all on second day | cutoff cash 50; sorted trial totals 63; sheet 59 = 3 + 50 + 6; income 10 − 4 = 6, empty window zero |
| ACCOUNTING-V05 | R06,R10,R11 | empty ledger; same books as V04, unknown and wrong target; close before activity, then close and re-close; post on seal; zero/negative net cases | exact refusals; equity credit 6 in profitable case, debit 0 or loss otherwise; original remains unchanged |

## Open questions, dead code & risks

The initial empty `window` at line 278 is overwritten by line 285 before a
read. The library does not verify that arbitrary records shaped like entries
passed to `post` were built by `entry`. Java exposes typed normalized records
and the record-shaped construction inputs; arbitrary interpreter records
forged in place of typed ledgers or entries are not an additional public type.
