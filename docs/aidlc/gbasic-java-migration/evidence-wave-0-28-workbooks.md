# Evidence: gbasic-java-migration — Wave 0 workbook examples

Six gBASIC workbook examples now have standalone Java 17 entry points and source-linked behavior specs. They use a dependency-free XLSX adapter and read the original workbook fixtures; the original programs and goldens are unchanged.

## Traceability

| Item | Value |
| --- | --- |
| Approved plan | [gbasic-java-migration](plan.md), Requesting user, 2026-12-20 |
| Inventory batch | `wave-0-28-workbooks` in [batches.json](../../../.migration/batches.json) |
| Branch | `devin/java-migration-wave-0-28-workbooks` |
| Base | `devin/1797735878-java-migration` (`7337f2af0bbe85bde0f641727ceb3acf97f818eb`) |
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

## Verification

| Check | Result | Evidence |
| --- | --- | --- |
| `cd java && mvn -B verify` | **BUILD SUCCESS** | 582 tests, 0 failures, 0 errors, 0 skipped; 15 in `WorkbookExamplesTest`. An isolated Maven dependency cache bypassed the shared cache's HTTP 429 error bodies. No POM or dependency versions changed. |
| Changed executable-line coverage | 831/920 (90.33%); target 80% | JaCoCo 0.8.12 XML lines intersected with changed production lines against the merged base. The repository has no `.aidlc/config.yml`. |
| Secure-coding review | Manual review only | Snyk integration and CLI, Semgrep and Gitleaks were unavailable. No automated scan result is claimed. |
| Data-handling scan | Clean | `data-handling scan: clean (base origin/devin/1797735878-java-migration)` |
| End-to-end local | 6/6 Java CLI journeys passed | All six original goldens matched byte-for-byte; temporary workbook cleanup and retained nested copy checked. |
| Design system / recording | Not applicable | No UI, browser surface, service stack, or accessibility changes. |

## Security and data handling

Workbooks are local, synthetic tracked fixtures and temporary copies, with no live or customer data. Archive paths are never extracted to disk. Workbook XML parsing disables DOCTYPE, external schema/DTD resolution, and XInclude; serialization disables external DTD/stylesheet references. The adapter bounds the number and aggregate inflated size of ZIP entries and rejects excessive formula token and range sizes. Recursive directory enumeration does not follow directory symlinks. No new runtime dependencies, subprocesses, service calls, or telemetry were added.

## Risk and rollback

This is a focused XLSX adapter, not a general Excel engine: only the workbook structures and formula families exercised by this batch are covered. Division and square root use DECIMAL128 precision; EXP, logarithms, and power outside the supported integer exponent range retain their existing approximate Java math behavior. The limits and Java error rendering on other archive formats have not been independently audited against the interpreter. Revert this batch's commits to remove the new examples, specs, and adapter; no legacy fixtures, schemas, or deployment state would need restoration.

## AI disclosure

Devin authored this batch against the approved plan. Human review is required before merge.
