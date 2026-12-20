# gBASIC to Java conventions

**Target:** Java 17 under `java/`, with Maven 3.6.3+ and standard Maven
layout. Run `cd java && mvn -B test` (or `mvn -B verify` to package and
generate coverage). The pinned build/test dependencies come from Maven
Central; production runtime support has no Maven dependencies. The deliverable
must run without the gBASIC interpreter, original source files or JNI calls
back to gBASIC. Clearly label any later external service or driver requirement.

- **Layout:** `org.gbasic.migration.stdlib` for shared libraries,
  `org.gbasic.migration.examples[.<domain>]` for examples, and
  `org.gbasic.migration.runtime` for compatibility types. Use PascalCase
  class names, stable directory packages and original source paths in deep
  docs. The target names in `.migration/batches.json` are assigned once;
  entry points use `main(String[] args)` and libraries expose the
  corresponding exports.
- **Numbers:** Preserve tagged exact `long`, exact `BigDecimal` with
  signed 64-bit mantissa and up to 18 decimal places, and IEEE 754 `double`.
  Keep decimal versus integer identity even when values compare equal.
  Decimal text is parsed without a binary intermediary. Reproduce the
  per-operation overflow/inexact rules and warning 2112; gBASIC number
  division and inexact math stay binary, not arbitrarily rounded decimal.
  Compare exact pairs mathematically; implement the runtime's operation-
  specific mixed comparison paths. Decimal `round` uses half away from zero.
- **Money and time:** A Money value pairs currency with a checked
  fixed-point amount (`BigDecimal` or signed scaled `long`; scale is
  currency minor digits plus four). Never use binary floating point to
  represent money or perform Java monetary arithmetic. Use explicit
  rounding per gBASIC operation, preserve cross-currency refusals and keep
  display (minor digits) distinct from full-precision transfer. Use
  `LocalDate`, `LocalTime`, `LocalDateTime` and `Instant` for the
  corresponding civil/UTC meanings, `ZoneId` at display boundaries, and
  explicitly distinguish fixed from calendar duration where required.
  **Intentional Wave 0 divergence (audit W0-01):** In native gBASIC,
  `m{USD}= "0.000001"` followed by
  `print money.text(m * 9007199254740993)` prints `9007199254.740992`
  because dispatch uses the exact scalar's cached binary64 value. Java
  `Money.of("USD", "0.000001").multiply(GbNumber.parse("9007199254740993")).text()`
  returns `9007199254.740993` by retaining the exact scalar. Multiplication
  by `3` returns `0.000003` in both. Keep the Java fixed-point result.
- **State and IO:** gBASIC is not PRO/5. Keep zero-based arrays, value/copy
  semantics, case-sensitive names, scoped module imports, ordered records,
  distinct `nothing`/`unknown` and three-valued logic. Use typed results and
  located errors with the source program's handling semantics, not PRO/5
  CALL/ENTER, STBL or ERR=/DOM=/END= conventions. Use NIO paths/streams,
  explicit encodings and injectable IO; keep side effects, refusal paths and
  fixture-relative paths observable.
- **Modules:** JDBC adapters for SQLite and Postgres (ODBC only when an
  equivalent supported driver/contract is approved); G-SQL requires its own
  contract and is not rewritten to SQLite. Use Java HTTP client or local
  fixtures for webclient. Defer the webserver/WebSocket and Qt UI adapters
  pending explicit contracts. Use hardened Java XML parsing and standard
  filesystem/ZIP APIs where compatible. Regex, XLSX, PDF and OCR need
  separate parity checks before choosing libraries. Use established
  Java security APIs for permitted crypto behavior, not custom implementations.
- **Parity:** Keep original goldens unchanged. In `java/src/test/`, map each
  test to its original source and oracle; compare stdout bytes, relevant
  stderr/status, refusal paths and output files, with controlled time zones,
  seeds, clocks and temporary directories. Where there is no golden, capture
  a fixture-backed source baseline and document any nondeterminism. Mark
  unavailable evidence explicitly; a stub or an untested adapter is not a port.

## Shared runtime and golden tests

- `GbNumber`: use `parse`, `integer` and `inexact` for authored numbers;
  use `calculate(op, right, warningSink)` for checked arithmetic and forward
  warning 2112 through the port's diagnostic channel. `compare` returns
  `UNORDERED` for NaN; Java object equality is not numeric equality.
- `Money`: use `Unit.iso` for ordinary ISO currencies, or an explicit
  `Unit(code, minorDigits)` when the source chooses a currency's exponent.
  `text()` preserves guard digits; `GbPrint` uses minor-unit rendering.
  The bootstrap does not supply the source currency register, rate table,
  allocation API, or the historical currency catalog.
- `GbDateTime` tracks display precision and clock-only values; `GbDuration`
  keeps calendar and exact components distinct. Use Java time types for
  civil/UTC calculations and add verified source-specific adapters only
  when needed.
- Use `GbPrint.print` (UTF-8, LF) or `GbPrint.format` for display; supply
  ordered records (e.g. `LinkedHashMap`) and `List` arrays. The renderer
  provides distinct `GbPrint.Missing.NOTHING` and `UNKNOWN`.
- Save one JUnit test per port or batch, not a central test registry.
  `GoldenTestSupport.assertStdout("examples/name.bas", Name::main, "arg")`
  compares bytes against the same-stem tracked `.out`, resolved from the
  repository root. Use `assertStdoutAgainst(Path, ...)` for alternate
  fixtures. The in-process helper captures only stdout; use separate
  tests for stdin, stderr, exit status, and filesystem side effects.
