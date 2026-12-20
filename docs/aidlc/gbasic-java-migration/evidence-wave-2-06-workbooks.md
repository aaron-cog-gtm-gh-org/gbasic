# Evidence: gbasic-java-migration — Wave 2 workbook reports

## Scope and traceability

Batch `wave-2-06-workbooks`, under the [approved migration plan](plan.md), ports five read-only workbook CLIs. The branch `devin/java-migration-wave-2-06-workbooks` starts at `f88d618b8189937513e1a7ac03e595ea50f088aa`, the tip of `origin/devin/1797735878-java-migration` at fetch and the Wave 1 close. No BASIC source, golden, dependency, adapter, or build configuration changed. The existing Grid, Frame, Consolidate, and XLSX reader are reused. Grid adds an opt-in numeric snapshot; the existing `Grid.of` keeps its numeric behavior.

| Source (relative to `examples/`) | Spec | Java entry (under `org.gbasic.migration.examples`) |
|---|---|---|
| `xlsx_consolidate_test.bas` | [XCT](../../specs/xlsx_consolidate_test.md) | `XlsxConsolidateTest` |
| `xlsx_cookbook/10_consolidate_many_sheets.bas` | [S10](../../specs/10_consolidate_many_sheets.md) | `xlsx_cookbook.Example10ConsolidateManySheets` |
| `xlsx_cookbook/08_sheet_to_frame.bas` | [S08](../../specs/08_sheet_to_frame.md) | `xlsx_cookbook.Example08SheetToFrame` |
| `xlsx_cookbook/09_messy_sheet.bas` | [S09](../../specs/09_messy_sheet.md) | `xlsx_cookbook.Example09MessySheet` |
| `xlsx_grid_test.bas` | [XGT](../../specs/xlsx_grid_test.md) | `XlsxGridTest` |

## Rule-to-test mapping

Tests are in [WorkbooksWave206Test.java](../../../java/src/test/java/org/gbasic/migration/examples/WorkbooksWave206Test.java). The golden test compares the five unchanged stdout files byte-for-byte. Subprocess tests additionally assert stderr, exit status, report order, and that all fixture bytes and directory file entries remain unchanged.

| Rules | Tests beyond the five tracked goldens |
|---|---|
| XCT-R01, S10-R01, S08-R01, S09-R01, XGT-R01 | `missingAndNonZipWorkbooksRefuseBeforeOutputForEveryEntry` |
| XCT-R02–R05, S10-R02–R04 | `xctV02TextAndNumericRateCellsStraddleInferenceBoundaryDifferently`, `xctV02InexactPercentRoundingMatchesNativeSignedBoundary`, `xctV02MissingOptionalRateIsPrintedBeforeRoundingRefusal`, `s10V02SupplyingRequiredBalanceAcceptsAllWithoutChangingLiteralNote` |
| XCT-R06–R07, S09-R02, XGT-R02, XGT-R07 | `trackedGoldensCoverTheFiveReports` |
| S08-R02–R04 | `s08V02WideQuantityAndMatchingAnchorDriveReport`, `s08V02WideCellUsesNativeKindsWithoutChangingDefaultGrid`, `s08V01SumReportsSkippedAndAllAbsentQuantities`, `s08V02BadQuantityAbortsAfterPrintingRows` |
| S09-R03–R04, XGT-R03–R04 | `xgtAndS09V02TotalsAreIndependentAndWarningsKeepTheirSite` |
| XGT-R05–R06 | `xgtV03MissingCleanFailsAfterSecondTableAndBeforeNoMatchReport`, `xgtV01UnmatchedAdjustmentsPrecedesMissingClean` |

## Native/Java CLI journeys

The five tracked workbooks matched stdout (also matched to each tracked golden), stderr (empty), and process exit (0). An additional 43 fixture/program combinations matched all three streams/status, without normalizing any output. All 48 pairs left their source/fixture copies unchanged and created no files in the working directory. The native process used `GBASIC_PATH=stdlib`; the Java process had `JDK_JAVA_OPTIONS` unset. No services or GUI are involved.

To reproduce any pair from the repository root after `make -j4` and `mvn -B verify` (from `java/`):

```bash
repo=$PWD
scratch=$(mktemp -d "$HOME/workbook-parity.XXXXXXXX")
source=xlsx_cookbook/08_sheet_to_frame  # use the path stem in the scope table
class=xlsx_cookbook.Example08SheetToFrame
fixture=messy                         # tapes for XCT and S10
mkdir -p "$scratch/cwd/examples/fixtures/xlsx" "$scratch/cwd/examples/$(dirname "$source")"
cp "$repo/examples/$source.bas" "$scratch/cwd/examples/$source.bas"
cp "$repo/examples/fixtures/xlsx/$fixture.xlsx" "$scratch/cwd/examples/fixtures/xlsx/"
ln -s "$repo/stdlib" "$scratch/cwd/stdlib"
# Optional: apply one fixture variant below in scratch/cwd before running.
(
  cd "$scratch/cwd" || exit 2
  find examples -type f -print0 | sort -z | xargs -0 sha256sum > ../before
  GBASIC_PATH=stdlib "$repo/gbasic" "examples/$source.bas" ignored </dev/null >../native.stdout 2>../native.stderr
  printf '%s\n' "$?" >../native.exit
  find examples -type f -print0 | sort -z | xargs -0 sha256sum > ../after-native
  env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" "org.gbasic.migration.examples.$class" ignored </dev/null >../java.stdout 2>../java.stderr
  printf '%s\n' "$?" >../java.exit
  find examples -type f -print0 | sort -z | xargs -0 sha256sum > ../after-java
)
for stream in stdout stderr exit; do diff -u "$scratch/native.$stream" "$scratch/java.$stream"; done
diff -u "$scratch/before" "$scratch/after-native"
diff -u "$scratch/before" "$scratch/after-java"
cmp "$repo/examples/$source.out" "$scratch/native.stdout"  # baseline only
```

Apply variants to independent copies of the same input. An XLSX is a ZIP:
rewrite only the given entry in the copy (JUnit's `fixture` helper shows
the exact cell XML). Use numeric `<c r="B2"><v>10</v></c>` or inline text
`<c r="A2" t="inlineStr"><is><t>bolt</t></is></c>` as appropriate.

| Variant | XML or file change | Observed native and Java results |
|---|---|---|
| Missing / not a ZIP | Remove the XLSX, or replace content with `not a zip` | All five exit 1 before stdout with source-located `xlsx.open: cannot read …` or missing ZIP end-of-central-directory diagnostic. |
| No Clean / no Report | Rename sheet to Other in `xl/workbook.xml` | XGT and S08 refuse missing Clean, with XGT printing through its Clean heading first. XGT and S09 refuse missing Report before printing. |
| No Adjustments | Change `>Adjustments<` to `>Fees<` in messy sheet1 XML | XGT prints through the anchoring heading, then exits 1: `stdlib/frame.bas:82:9: keys: argument must be a record`. |
| Changed total | messy sheet1 B11: 340 → 339 | XGT/S09 extract sum 340 and independently print 339. |
| Missing Q1 Units | Remove messy sheet1 B6 | XGT/S09 print sum 220 and warn [2111] at 73:32 / 51:40 respectively, exit 0. |
| Changed quantity and matching anchor | messy sheet2 A2 text = No Such Anchor, B2 numeric = 2147483648 | S08 prints total 2147483673 and anchor ok=true. |
| Missing quantities | Remove B2 only, or B2/B3/B4 from messy sheet2 | S08 warns [2111] at 28:26; total 25 or unknown, exit 0. |
| Invalid quantity / absent column | messy sheet2 B2 = text ten, or B1 header Qty → Quantity | S08 exits 1 at 28:26 after rows, identifying bad element for text; no element detail when column is absent. |
| Wide or mixed quantity | messy sheet2 B2 numeric = 9007199254740993, optionally B3 numeric = 0.1 | B2 loads as exact 9007199254740992; S08 total 9007199254741017 for integer-only or 9007199254740996 for mixed. |
| Exact text and workbook rounding | tapes sheet2 C2 text `1.00000000000000001`, same numeric scalar, or text `0.99999999999999999` | XCT/S10 distinguish >1 text from XLSX numeric rounded to 1. Just-under-1 text retains every digit in the merged report. |
| Wide rate | tapes sheet2 C2 numeric `9223372036854775808` or `-9223372036854775808`, or text `9223372036854775807` | XCT/S10 display the large binary64 scaled rate; Linux/x86-64 XCT's second display reaches the native scaled-integer rounding boundary and prints `-9223372036854776%`. |
| Missing rate | tapes sheet1 C1 text Int Rate → Other | Both print unknown rate in consolidated rows. XCT then refuses rounding at 69:39, S10 exits 0. |
| Accept all | tapes sheet4 add B1 text Balance and B2 numeric 100, each before its C cell | Both accept CU_D and still print the literal status explanation. |

Also compared a workbook with changed row element indices (but original cell
references) for S08: the cells and the output were unchanged on both sides.

## PR #51 review: exact authored cells

Before changing Java, we ran this standalone native probe. Save the following as
`$HOME/workbooks-grid-review.gbas` and run
`GBASIC_PATH=stdlib ./gbasic "$HOME/workbooks-grid-review.gbas"` from the repository root:

```basic
load grid
s = "Review"
wb = xlsx.new(s)
amount = {USD}"9007199254740.993"
decimal_value = 9007199254740.993
xlsx.set(wb, s, "A1", amount)
xlsx.set(wb, s, "B1", decimal_value)
g = grid.of(wb, s)
print "Money input: " + money.text(amount)
print "Decimal input: " + decimal_value
print "Money cell (" + grid.kind_at(g, 1, 0) + "): " + grid.at(g, 1, 0)
print "Decimal cell (" + grid.kind_at(g, 1, 1) + "): " + grid.at(g, 1, 1)
print "Money cell delta from exact input: " + (grid.at(g, 1, 0) - decimal_value)
print "Decimal cell delta from exact input: " + (grid.at(g, 1, 1) - decimal_value)
```

Native stdout (exit 0, empty stderr):

```text
Money input: 9007199254740.993000
Decimal input: 9007199254740.993
Money cell (number): 9007199254740.99
Decimal cell (number): 9007199254740.99
Money cell delta from exact input: -0.001953125
Decimal cell delta from exact input: -0.001953125
```

Java intentionally differs for cells explicitly backed by Money, `BigDecimal`, or
an exact-decimal `GbNumber`. The workbook retains that provenance in its ignorable
gBASIC cell metadata, including through a Java save/reopen. The opt-in grid returns
the original exact decimal amount without a binary64 conversion. A currency
format on its own does not identify an authored Money value; unmarked XLSX
numbers still get the native binary64 conversion. This also applies to older
workbooks without the provenance metadata.

`GridTest` covers Money (default and General formats), both exact-decimal input
types, save/reopen, and a currency-formatted ordinary number overwriting an exact
value. Both exactness tests failed before the fix, each returning
`9007199254740.992` instead of `9007199254740.993`.
`WorkbooksWave206Test.s08SumsExplicitDecimalCellsWithoutRounding` covers a report
that sums a marked decimal with ordinary numbers. The 48 CLI parity comparisons
above were rerun: stdout, stderr, and exit status still match and artifacts
remain unchanged.

The re-review found that DOM-based editors could retain an authored-decimal
marker when writing an ordinary integer. `GridTest.allEditorsReplaceExactCellProvenanceAcrossSaveAndReopen`
checks both directions for `GbXlsx`, `XlsxWorkbook`, and `XlsxCookbookWorkbook`:
ordinary `9007199254740993L` reopens as native `9007199254740992` after replacing
either an exact decimal or Money; each editor also marks newly authored decimals
and Money, including Money written to a currency-formatted cell.
`formulaSettersClearAuthoredProvenance` checks the two formula setters.
`allRecalculatorsReplaceCachedValueProvenance` checks that all three recalc paths
clear old markers, even when the cached number stays the same, and mark
Money-derived formula results. Sheet layout edits and unchanged cells retain
their provenance. Cookbook recipe 04 writes the same ordinary numeric cell as
its native source, not a Money value; this preserves the native deterministic
ZIP byte count in its tracked golden. The intentional divergence is tracked as **W2-06-01** in
[`.migration/progress.md`](../../../.migration/progress.md).

## Build, scans and limitations

- `cd java && env -u JDK_JAVA_OPTIONS mvn -B verify`: `Tests run: 1148, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. This includes three new re-review regression tests. JaCoCo XML shows 314/324 changed executable production lines covered against the migration base (96.9%) and 30/30 for the re-review fix (100%); AIDLC's configured coverage gate does not apply because the repository has no `.aidlc/config.yml`.
- Native dependencies: `sudo -n apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`; `make -j4` and `make dev -j4` built the native tools. `tests/run_grid.sh` and `tests/run_consolidate.sh` passed their golden and domain tiers (14 and 20 library assertions respectively). Valgrind was not installed.
- Semgrep 1.190.0 with `p/owasp-top-ten`, `p/secrets`, `p/java`, metrics off: 99 rules with 0 findings for the original batch, review fix, and all six Java files changed by the re-review. No network/services or new runtime dependencies in the applications. The CLI reports are intended for these local synthetic workbook fixtures, not as hardened upload endpoints. Existing XLSX container/XML error behavior beyond the probed missing file, missing sheet, and invalid ZIP header is not exhaustively mapped. No other malformed workbook, architecture, or OS was tested.
- Fixtures are synthetic. No writes, secrets, database reads, or customer data. The AIDLC data-handling diff scan was clean against the migration base. No UI changes; no design-system check applies.
- No assigned adapter branch is deferred. G-SQL/SQLite examples named in the inventory remain outside this batch. An independent parity audit and the PR are owned by the lead. Roll back by reverting the additive batch commit.
- The full two-lane native gate remains a final-rollup check per [.migration/progress.md](../../../.migration/progress.md) and was not run for this batch. No GitHub Actions result is claimed.
