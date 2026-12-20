# Evidence: gbasic-java-migration — Wave 0 workbook examples

Six gBASIC workbook examples now have standalone Java 17 entry points and source-linked behavior specs. They use a dependency-free XLSX adapter and read the original workbook fixtures; the original programs and goldens are unchanged.

## Traceability

| Item | Value |
| --- | --- |
| Approved plan | [gbasic-java-migration](plan.md), Requesting user, 2026-12-20 |
| Inventory batch | `wave-0-28-workbooks` in [batches.json](../../../.migration/batches.json) |
| Branch | `devin/java-migration-wave-0-28-workbooks` |
| Base | `devin/1797735878-java-migration` (`21f83870b5b1b99ffb98b352e61e3ce4ca113b88`) |
| Scope changes | None. Adapter supports the selected examples, not the entire XLSX module. |
| Risk | High (plan); file, archive and formula behavior is local. |

## Acceptance criteria and local journeys

Compiled the production and test sources with JDK 17, ran the tests using JUnit Platform Console 1.11.4, then packaged the classes with the JDK `jar` tool. Each CLI journey used a separate Java process in an isolated working directory, compared stdout bytes to the original golden, and exited 0 with no application errors. No interpreter, database, service, mocks, or network access was needed by the programs.

| Source spec and rules | Golden journey | Branch or side-effect evidence |
| --- | --- | --- |
| [Recalc](../../specs/xlsx_recalc_test.md), R1–R5 | `recalcGolden` | `recalcUsesEditedInputsAndKeepsCycleCaches`; output removed |
| [Shared formulas](../../specs/xlsx_shared_formula_test.md), R1–R6 | `sharedFormulaGolden` | `sharedContinuationComputesFromTheTranslatedInput`; recalc uses edited data and preserves continuation on disk |
| [Text and math](../../specs/xlsx_textmath_test.md), R1–R4 | `textmathGolden` | `reportsDisagreementsAndDistinguishesMissingAndEmptyCells` |
| [Try open](../../specs/xlsx_try_open_test.md), R1–R6 | `tryOpenGolden` | `badContainersShareTheRaisingVerdictAndMissingPathGetsItsOwnReason`, `walksAdditionalDirectoryLevels`, `opensTheZipBeforeParsingIndividualWorksheets`; nested XLSX bytes preserved |
| [Workbook recalc](../../specs/xlsx_workbook_recalc_test.md), R1–R6 | `workbookRecalcGolden` | `workbookRecalcReadsExternalCachedValuesUntilCrossSheetRecalc`; output removed |
| [Write](../../specs/xlsx_write_test.md), R1–R5 | `writeGolden` | `writeRefusesFormulaOverlayAndPreservesOpaqueParts`; both outputs removed |

The merged base has no Java XLSX runtime. This batch retains its workbook adapter, reuses the base's `Money` type, and follows PR #20's BigDecimal formula approach. Numeric cell XML is parsed and cached formula results are written without binary floating-point conversion. The regression saves USD 0.10 and USD 0.20, reopens the workbook, verifies the exact 0.30 sum, then recalculates and reopens again to check the persisted formula cache. A higher-precision decimal input also retains digits beyond binary64 precision.

### PR #31 review: workbook formula precision

The positive integer path for `^` and `POWER` uses exact `BigDecimal.pow` without the former 1,000 cutoff. Negative integer powers divide one by the exact positive power using DECIMAL128. Integer exponents outside the JDK's supported range return `#NUM!`, not a floating-point result. For USD 1.000001 raised to 1001, the old floating-point path gives `1.0010015006666257`; the new full-precision decimal, rounded to DECIMAL128 for comparison, gives `1.001001500666708091584834994213335`.

| Paths audited | Numeric behavior |
| --- | --- |
| Workbook set/read/recalc/cache, formula text coercion, scalar display | Decimal text in/out; `Money.amount()` and `BigDecimal` never go through binary floating point. |
| Arithmetic, percent, comparisons, aggregates, rounding, time, and numeric coercions | Decimal operations. Terminating division and exact square roots preserve all digits; repeating quotients and irrational square roots use DECIMAL128. |
| `LEN`, `FIND`, `SEARCH`, `CODE`, `HOUR`, `MINUTE`, `SECOND`, `SIGN`, `PI` | Exact integer results where applicable; `PI` uses a DECIMAL128 decimal constant. |
| `EXP`, `LN`, `LOG10`, `LOG`, non-integer `^` and `POWER` | The only formula paths that still convert decimal inputs to binary floating point; retain the existing gBASIC-style approximations. |

`WorkbookExamplesTest.formulaMatrixPreservesDecimalResultsThroughRecalcAndSave` covers 72 cases across the supported operators and functions through `set`, `setFormula`, `evaluate`, `recalc`, and save/reopen. Numeric results are compared to BigDecimal controls with exact equality, ignoring scale. Only the six floating-point cases use an absolute tolerance of `1e-15` against high-precision decimal controls. Text, booleans and error results are compared directly.

## Verification

| Check | Result | Evidence |
| --- | --- | --- |
| `cd java && mvn -B verify` | **BUILD SUCCESS** | 736 tests, 0 failures, 0 errors, 0 skipped; 16 in `WorkbookExamplesTest`. An isolated Maven dependency cache bypassed the shared cache's HTTP 429 error bodies. No POM or dependency versions changed. |
| Changed executable-line coverage | 898/942 (95.33%) against the migration base; 44/45 (97.78%) for the review fix; target 80% | JaCoCo 0.8.12 XML lines intersected with changed production lines. The repository has no `.aidlc/config.yml`. |
| Secure-coding review | Manual review only | Snyk integration and CLI, Semgrep and Gitleaks were unavailable. No automated scan result is claimed. |
| Data-handling scan | Clean | `data-handling scan: clean (base origin/devin/1797735878-java-migration)` |
| End-to-end local | 6/6 Java CLI journeys passed | All six original goldens matched byte-for-byte; temporary workbook cleanup and retained nested copy checked. |
| Design system / recording | Not applicable | No UI, browser surface, service stack, or accessibility changes. |

## Security and data handling

Workbooks are local, synthetic tracked fixtures and temporary copies, with no live or customer data. Archive paths are never extracted to disk. Workbook XML parsing disables DOCTYPE, external schema/DTD resolution, and XInclude; serialization disables external DTD/stylesheet references. The adapter bounds the number and aggregate inflated size of ZIP entries and rejects excessive formula token and range sizes. Recursive directory enumeration does not follow directory symlinks. No new runtime dependencies, subprocesses, service calls, or telemetry were added.

## Risk and rollback

This is a focused XLSX adapter, not a general Excel engine: only the workbook structures and formula families exercised by this batch are covered. Very large exact powers can consume substantial memory and time proportional to their result size; they do not silently switch to double. The limits and Java error rendering on other archive formats have not been independently audited against the interpreter. Revert this batch's commits to remove the new examples, specs, and adapter; no legacy fixtures, schemas, or deployment state would need restoration.

## AI disclosure

Devin authored this batch against the approved plan. Human review is required before merge.
