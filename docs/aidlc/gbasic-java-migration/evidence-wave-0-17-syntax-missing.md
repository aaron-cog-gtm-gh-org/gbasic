# Evidence: gBASIC Java migration, wave 0 syntax and missing imports

## Summary

Port seven syntax-regression fixtures to standalone Java 17 and preserve
their runtime stdout, diagnostics and exit status. The native load-suggestion
regressions remain native tool tests, not Java program stdout oracles.

## Traceability

| Item | Value |
|---|---|
| Plan | [Approved migration plan](plan.md), approved 2026-12-20 |
| Batch | `wave-0-17-syntax-missing` in [batches.json](../../../.migration/batches.json) |
| Base | `devin/1797735878-java-migration` (`2bf35764`, merged into the feature branch) |
| Implementation | `devin/java-migration-wave-0-17-syntax-missing` / `d04f270a778b701d054deb5527893941eb7e1c6d` |
| Risk | Parent plan: high; this batch adds fixed-input CLI programs and no adapters |
| Plan deviations | None; the interpreter's source-rewriting tool is not migrated here |

## Acceptance criteria and source trace

| Program | Java entry point | Source rule/vector tests in `SyntaxMissingWave17ParityTest` |
|---|---|---|
| [add_uses_builtins_test](../../specs/add_uses_builtins_test.md) | `AddUsesBuiltinsTest` | AB-R01–02: `abV01BuiltinsPrintValuesNotRewrittenSource`; AB-R03 remains a native tool check |
| [add_uses_test](../../specs/add_uses_test.md) | `AddUsesTest` | AU-R01–02: `auV01UndefinedFunctionStopsBeforePrintingOrApplyingModifier`; AU-R03–04 remain native tool checks |
| [comparison_lens_parser_hardening_test](../../specs/comparison_lens_parser_hardening_test.md) | `ComparisonLensParserHardeningTest` | PH-R01–07: `phV01CallsLensAndAssignmentMatchGolden`, `phV02AllFalseBranchesSkipTheirLines` |
| [comparison_lens_test](../../specs/comparison_lens_test.md) | `ComparisonLensTest` | CL-R01–16: `clV01AllLensesMatchGolden`, `clV02OrderAndRounding`, `clV03DistinctTextAndReversedCalendarPairsDoNotMatch` |
| [modifier_escape_test](../../specs/modifier_escape_test.md) | `ModifierEscapeTest` | ME-R01–09: `meV01ClauseAndLiteralOutputsMatchGolden`, `meV02ByteBoundariesAndUnmatchedReport`, `meV03RawClauseAndDecodedSeparatorsAreEquivalent` |
| [modifier_library_regression_test](../../specs/modifier_library_regression_test.md) | `ModifierLibraryRegressionTest` | ML-R01–10: `mlV01LibraryResolutionMatchesGoldenAndWarnings`, `mlV02PrivateFirstLastQualifiedAndLocalAssignmentResolution`, `mlV03LibraryComparisonsAreDistinct` |
| [modifier_string_helpers_test](../../specs/modifier_string_helpers_test.md) | `ModifierStringHelpersTest` | MS-R01–05: `msV01StringHelpersMatchGolden`, `msV02WhitespaceVersusExplicitSeparatorAndUnicodeLength`, `msV03JoinOnlyInsertsSeparatorsBetweenElements` |

## Verification

| Check | Result |
|---|---|
| Maven | `cd java && mvn -B verify`: 335 tests, 0 failures, 0 errors, 0 skipped; `BUILD SUCCESS` |
| Coverage | 221/231 changed executable lines (95.7%); target 80% |
| Security | Manual changed-code review completed; no Snyk connector or Snyk, Semgrep, or Gitleaks executable available |
| Data handling | `data-handling scan: clean (base 2bf35764)` |
| Design system/accessibility | Not applicable: terminal-only fixtures |
| End-to-end | 7/7 packaged Java entry points match native stdout, stderr and exit status |

## Coverage

The coverage hook reported `. has no .aidlc/config.yml; the aidlc coverage
gate does not apply.` The plan's fallback 80% was measured directly from
`java/target/site/jacoco/jacoco.xml` by summing executable line counters for
the seven added example source files. The batch uses the upstream
`GbStrings.codepointLength` and `GbText` helpers unchanged. The
`AddUsesTest` refusal check
runs in a subprocess, so its three lines are not credited by the agent.
The first Maven Central request was rate-limited (HTTP 429); the pinned
artifacts were cached through a Maven Central mirror with strict checksum
verification before the exact `mvn -B verify` command succeeded. No project
settings or dependency versions changed.

## Security and data handling

The ports do not read user-controlled paths, evaluate arbitrary code, use
network, run child processes, or add library dependencies. The only
subprocess is the test JVM used to observe the intentional exit 1; its
executable and arguments are passed directly, without a shell. Explicit
split delimiters are literal, not executable regular expressions. The
vectors use synthetic names/values from the original fixtures and add no
customer data, logs, or secrets.

## End-to-end validation

The Maven JAR was invoked with `java -cp <jar> <main-class> ignored` from a
directory outside the source tree, without the interpreter or the BASIC
files on the classpath. Native stdout/stderr were captured separately with
`./gbasic examples/<program>.bas`. The seven Java calls matched both byte
streams; six exited 0 and `AddUsesTest` matched the native exit 1. The two
native `--add-uses` and one `--add-loads` calls also matched their three
unchanged tool goldens. No services, ports, or external substitutes were
needed; no visual recording applies.

## Risk and rollback

These ports retain executable behavior, not the native parser or
load-suggestion tool. Native parser/tool tests remain unchanged.
Reverting the additive batch commits leaves native callers, source and
goldens untouched.

## AI disclosure

Devin authored this change following the approved AIDLC plan. Human review
and independent wave parity audit are still required before merge.
