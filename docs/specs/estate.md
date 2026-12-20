# estate — gBASIC parity contract

## Identity & role

Wave 0 `stdlib/estate.bas` → `org.gbasic.migration.stdlib.Estate`.
Synthetic lineage and relationship estate consumed by `tests/estate_test.bas`
and `tests/estate_live_test.bas`. There are no library loads.

## Entry contract

`spec()` returns the complete declaration. `truth(sp)`, `catalog(sp,source)`,
`ddl(sp,dialect)`, and `objects(sp)` read a caller-supplied declaration
without mutating it. Source qualifies catalog IDs; dialect is case-sensitive.
No globals, exit codes or implicit side effects.

## Files, keys & record layouts

There are no opened files, database connections, or IOLISTs. Table rows
declare `schema,name,columns`; constraints declare `from,to,enforced,kind`
and optional `note`; decoys `from,to,why`; undiscoverables `fact,why`;
modules `schema,name,kind,body,reads,writes` and optional `columns,gap,dialects`;
column lineage `column,via,from`; divergence `a,b,share,because`.
Catalog table keys are `source.schema.table`; column keys append
`.column`. Table values have `source,catalog,schema,table,column,type`;
column values have `source,catalog,schema,table,column,type_name,position,nullable`.

## Precision, date & quirk notes

No arithmetic or dates execute in the library: decimal literals and formulas
are SQL text, which must retain their bytes. In particular, only the literal
space-delimited ` || ` is replaced for SQL Server, not arithmetic ` + `.
Catalog marks even primary-key columns nullable, type names are empty, and
edges are always empty; this is synthetic catalog data rather than a live scan.

## Exhaustive business rules & branches

Ranges below refer to `stdlib/estate.bas`.

| Rule | Lines | Trigger | Calculation / mutations | Observable result |
|---|---|---|---|---|
| ESTATE-R01 | 39–93 | spec | construct four schemas and eleven ordered table declarations | includes the uncorrected `manual_entery` column and warehouse lookup/decoy tables |
| ESTATE-R02 | 94–139 | spec | declare seven relationships, four decoys, staging null region, one scheduling fact | only contract's foreign key is enforced by the default declaration |
| ESTATE-R03 | 140–200 | spec | declare seven SQL modules and their independent reads/writes; two views declare ordered output columns | dynamic rebate has a gap and an explicit SQL Server allowlist |
| ESTATE-R04 | 201–255 | spec | declare nine column lineages, two origins, and the net/gross divergence | restated column has two writers; constant account code has a writer but no source columns |
| ESTATE-R05 | 258–267 | truth | project eight fields with `modules` renamed to `flows` | relationship enforcement, decoys, gaps and text retained unchanged |
| ESTATE-R06 | 278–307 | catalog | append all table declarations; append modules with a columns field as VIEW; for each column take first space-separated token after trim; one-based position; test case-insensitive `primary key` substring | ordered table and column maps; empty strings for catalog/column metadata, nullable true; primary key IDs in iteration order; empty edges |
| ESTATE-R07 | 321–340 | ddl | reject any dialect except `postgres`/`sqlserver`; emit all schema creates; only SQL Server rewrites concatenation | exact refusal below or dialect-specific create statements |
| ESTATE-R08 | 341–359 | ddl | clone column declarations then inspect each relationship; append FK only if enforced and its source schema and name match the current table | ordered table-create statements; unforced/nonmatching relationships omitted |
| ESTATE-R09 | 360–387 | ddl | skip a module only if dialects field is present and missing current dialect; view emits CREATE VIEW; every other kind uses SQL Server procedure or PostgreSQL void SQL function | ordered commands with transformed body for SQL Server; no SQL execution |
| ESTATE-R10 | 390–399 | objects | append each table's qualified name then each module's, regardless of dialect allowlist | flat ordered list, including dynamic rebate |

## External calls & error propagation

Only structural, string and list builtins. Unsupported dialect raises
`estate: ddl supports "postgres" and "sqlserver"; SQLite has no stored procedures and MariaDB has no schemas, so neither can carry this estate`.
No error traps or connections; emitted DDL is not run.

## Test-vector seeds

| Vector | Rules | Inputs | Expected |
|---|---|---|---|
| ESTATE-V01 | R01–R06,R10 | fixed declaration, source `test` | 4 schemas, 11 tables + 2 views, 8 declared PKs, 7 relationships, 4 decoys, 9 lineage rows, 18 objects |
| ESTATE-V02 | R07–R09 | fixed declaration, postgres and sqlserver, then sqlite | 21/22 DDL lines respectively; one FK; arithmetic preserved; concatenation rewritten only in SQL Server; gap skipped only in postgres; sqlite refused |
| ESTATE-V03 | R06–R10 | two-table synthetic declaration with mixed-case PK, enforced and uncontrolled associations, custom view and empty module allowlist | exact emitted table/view SQL and source-qualified key/column metadata; empty-allowlist module appears in objects but not emitted |

## Open questions, dead code & risks

Line 368 documents the intentional no-op for disallowed dialects.
The SQL is an input to separate integration suites; these ports test text,
not acceptance or physical catalog behavior in an engine.
