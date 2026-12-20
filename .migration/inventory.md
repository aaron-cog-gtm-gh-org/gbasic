# gBASIC to Java: source inventory

Snapshot: `58c96c9a432c9b7a154f2a48578509b2255543ae` (`origin/master`).
Scope is all tracked gBASIC source files under `stdlib/` and `examples/`.
Files under `tests/` and nonprogram assets are not conversion units; relevant
existing suites, goldens and fixtures can still be parity evidence.

## Coverage

| Directory | `.bas` | `.gbas` | `.gb` | Total |
| --- | ---: | ---: | ---: | ---: |
| `stdlib/` | 67 | 0 | 0 | 67 |
| `examples/` | 456 | 1 | 20 | 477 |
| **Total** | **523** | **1** | **20** | **544** |

The 457 examples with modern extensions are not the entire example tree:
20 legacy `.gb` files still run and are included, per
[`source_ext.h`](../include/source_ext.h). Every file decoded as UTF-8
(543 without a BOM, one with); all use LF. No binary/tokenized files were found.
433 units have a same-stem `.out` or `.err`; others may have suite-specific
oracles or need a reproducible baseline.

Each file belongs to exactly one bucket: **544 = 471 example entry points +
72 shared utility/library files + 1 unproven root**. Entries are declared
`program` bodies or executable example scripts; their domain is their
example subdirectory (root-level examples are language/library demos).
The 72 library files are the 67 stdlib files and five loaded example
providers. The only unproven root is `examples/libs/text.bas`; it declares
`text`, but `examples/use_test.bas` uses its in-file `text` instead.
Retain it until a deep-doc worker can establish its purpose.

The source-path keys in [call_graph.json](call_graph.json) are the complete
file map. Each row contains the entry/library declarations found, bucket,
domain, wave, dependencies, reverse dependencies, and sibling oracle paths.
Example CLI entry points are run from the corresponding file (among other
drivers, `tests/run_examples.sh`); `examples/gbasic_site/deploy/gbasic-site.service`
is a separate deployment entry point.

## Load resolution and limits

A mechanical lexical scan of every tracked program ignored apostrophe comments
and quoted strings, including multiline strings, when finding statement starts.
The graph adapts the plugin's PRO/5 CALL/RUN scan to gBASIC's `load` and
legacy `use`. Explicit `from` paths resolve relative to the loading file.
In-file declarations are checked before named sibling/vendored libraries,
then the checked-in stdlib, then declaration-based fallback (matching the
normal source-tree search in `src/eval.c`, without external overrides).
`.gbas` precedes `.bas` for implicit library lookup; `.gb` may be loaded
from an explicit path. Native modules are captured separately from file edges.
File edges allow both aliases and multiple libraries declared in a file.

**491 load sites = 406 cross-file resolutions + 15 in-file resolutions +
69 native-module loads + 1 unresolved static reference**. These include
487 explicit statements and four implicit `web` imports registered by
`server` declarations (`server_register` in `src/eval.c`). The sole unresolved
literal is `examples/inline_if_test.bas:70`: `if false then load
inline_if_unused_library` intentionally uses a missing library to exercise
the grammar without loading it. Preserve that behavior. **Unresolved dynamic
loads: 0.** The grammar takes an identifier or string literal, not an expression;
the scan does not claim to resolve function values or runtime IO destinations.

The graph records 41 first-argument literal IO calls, with a reverse lookup
for 10 matched tracked files (under `examples/fixtures/xlsx/`). Use
`tracked_literal_io_index` for the matching read/open sites and
`literal_io` for unmatched names/paths. This is a lower bound: computed and
non-first-argument paths, open-handle methods, schemas, source-directory
overrides and ownership have to be reviewed in deep docs. PRO/5
`STBL`, `IOLIST` and keyed channels are not the applicable language model;
catalogue actual gBASIC files, workbook/SQL schemas and global state per program.

The main shared choke points (distinct direct caller files) are
`stats` (29), `finio` (26), `frame` (25), `dates` (22),
`finance` (16), `finio_all` (15), `chart` (14), `lending` (13),
`llm` (10) and `grid` (9). Port each once; its full consumer list is
in the graph. A file-level load can be conditional or local to a library in
the file; it is not proof that all its exported functions need that adapter.

## Leaf-first waves

The wave is zero for a file with no cross-file loads, otherwise one more than
the highest dependency wave. No cross-file cycles were found. Wave 0 also
owns shared Java types/helpers (not counted as source units).

| Wave | Source units | Of which carry a proposed adapter deferral |
| ---: | ---: | ---: |
| 0 | 319 | 92 |
| 1 | 99 | 19 |
| 2 | 76 | 9 |
| 3 | 29 | 3 |
| 4 | 21 | 0 |
| **Total** | **544** | **123** |

**Recommended POC (6 files):** `stdlib/accounting.bas` and
`examples/money_test.bas` from Wave 0; the four numbered programs in
`examples/accounting_cookbook/` from Wave 1. All five executable examples
have sibling goldens; `tests/run_accounting.sh` and
`tests/run_accounting_cookbook.sh` cover the library and ledger invariants.
This slice is dependency-closed and does not require a database, GUI or
network service. Complete and audit the POC leaves before its callers; the
remaining full-scope rollout follows the same ordering independently.

## Proposed deferrals (not removals from scope)

The named capabilities are lexical signals propagated over file-level load
edges, not an execution trace. The exact flagged paths and their originating
files are in each program's `deferral` object and in [progress.md](progress.md).
Some counts overlap; a deep-doc worker should narrow each tag to the required
entry points and unblocked exports before deferring a whole file.

| Tag | Units | Reason and next step |
| --- | ---: | --- |
| `qt-ui` | 43 | `examples/ui/`, `examples/ui_cookbook/`, and `examples/bag/{editor,gui}.bas`. Swing/JavaFX can reproduce workflows, not Qt widgets/events verbatim; agree on visual and interaction parity first. |
| `gsql` | 26 | `examples/gsql_cookbook/`, `stdlib/{gsql_shell,dbframe}.bas` and DB-frame workbook consumers. SQL syntax, typed values, file format and concurrency semantics are not SQLite substitutes. Require a separate compatibility contract. |
| `web-runtime` | 6 | `stdlib/{web,websocket}.bas`, `examples/gbasic_site/{site,site_postgres}.bas`, `examples/notes_server/notes.bas`, and `examples/steward/steward.bas`. Require request/response, event ordering, routing and WebSocket lifecycle contracts. |
| `external-services` | 20 | Includes the ODBC cookbook, Postgres site/module tests, and parts of discovery/retrieval. Use isolated synthetic fixtures; choose the required driver/dialect and do not use production credentials or services. |
| `sqlite-jdbc` | 18 | Includes `sqlite_module_test.bas`, EDGAR, workbook and DB-frame cases. Stage after an offline JDBC driver and tests for bindings, locks, transactions and errors are ready. |
| `native-runtime` | 23 | Includes actor/mailbox, process/native IO, and OCR programs. Agree on process isolation/IPC, timeouts, and optional external tool/fixture parity before porting the affected surface. |

Before broader waves, review live HTTP/LLM calls (use fixture replay), XLSX,
PDF and regex integrations for dependency/parity cost. These are not covered
exhaustively by the automatic deferral tags. Native LLVM/AOT implementation
and `gbasic --build` suites are interpreter/toolchain concerns outside the
program conversion. The executable CLI load-suggestion regression
`examples/add_uses_test.bas` is in scope as source, but its
`--add-loads` oracle is a tool behavior; do not mistake it for equivalent Java
program output. Resolve oracle handling separately.
