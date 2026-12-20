# gBASIC to Java conventions

**Target:** Java 17 under `java/`, with standard Maven layout and a
dependency-free POC. Maven is proposed for the project; neither Maven nor
Gradle is installed or cached on this box. Use `javac --release 17` and
`jar` for the initial offline compile/package path. Confirm `mvn -o verify`
only once its pinned plugins/dependencies are provisioned. The deliverable
must run without the gBASIC interpreter, original source files or JNI calls
back to gBASIC. Clearly label any later external service or driver requirement.

- **Layout:** `org.gbasic.migration.stdlib` for shared libraries,
  `org.gbasic.migration.examples[.<domain>]` for examples, and
  `org.gbasic.migration.runtime` for compatibility types. Use PascalCase
  class names, stable directory packages and original source paths in deep
  docs; resolve collisions before coding. Entry points use `main(String[] args)`;
  libraries expose only the corresponding exports.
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
