package org.gbasic.migration.examples;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import org.gbasic.migration.examples.xlsx_cookbook.Example08SheetToFrame;
import org.gbasic.migration.examples.xlsx_cookbook.Example09MessySheet;
import org.gbasic.migration.examples.xlsx_cookbook.Example10ConsolidateManySheets;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Grid;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class WorkbooksWave206Test {
    private static final String MESSY = XlsxGridTest.MESSY;
    private static final String TAPES = XlsxConsolidateTest.TAPES;
    private static final String REPORT = "xl/worksheets/sheet1.xml";
    private static final String CLEAN = "xl/worksheets/sheet2.xml";
    private static final String WORKBOOK = "xl/workbook.xml";
    private static final String XGT = "examples/xlsx_grid_test.bas";
    private static final String XCT = "examples/xlsx_consolidate_test.bas";
    private static final String S08 = "examples/xlsx_cookbook/08_sheet_to_frame.bas";
    private static final String S09 = "examples/xlsx_cookbook/09_messy_sheet.bas";
    private static final String S10 = "examples/xlsx_cookbook/10_consolidate_many_sheets.bas";
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root")).toAbsolutePath();
    @TempDir Path root;

    @Test
    void trackedGoldensCoverTheFiveReports() throws IOException {
        assertStdout(XGT, XlsxGridTest::main, "ignored");
        assertStdout(XCT, XlsxConsolidateTest::main, "ignored");
        assertStdout(S08, Example08SheetToFrame::main, "ignored");
        assertStdout(S09, Example09MessySheet::main, "ignored");
        assertStdout(S10, Example10ConsolidateManySheets::main, "ignored");
    }

    @Test
    void s08V02WideQuantityAndMatchingAnchorDriveReport() throws Exception {
        fixture(MESSY, new Patch(CLEAN, text("A2", "bolt"), text("A2", "No Such Anchor")),
                new Patch(CLEAN, numeric("B2", "10"), numeric("B2", "2147483648")));
        var result = run(Example08SheetToFrame.class);
        assertOk(result);
        assertLine(result, "  No Such Anchor  qty 2147483648  @ 0.25");
        assertLine(result, "total units = 2147483673");
        assertLine(result, "spec matching nothing: ok = true");
    }

    @Test
    void s08V02WideCellUsesNativeKindsWithoutChangingDefaultGrid() throws Exception {
        Path path = fixture(MESSY, new Patch(CLEAN, numeric("B2", "10"), numeric("B2", "9007199254740993")));
        var workbook = GbXlsx.open(path);
        var grid = Grid.ofWithNativeNumbers(workbook, "Clean");
        var units = assertInstanceOf(GbNumber.class, grid.at(2, 1));
        assertEquals(GbNumber.Kind.INTEGER, units.kind());
        assertEquals("9007199254740992", units.toString());
        var price = assertInstanceOf(GbNumber.class, grid.at(2, 2));
        assertEquals(GbNumber.Kind.INEXACT, price.kind());
        assertEquals("0.25", price.toString());
        assertEquals("9007199254740993", GbPrint.format(Grid.of(workbook, "Clean").at(2, 1)));
        var result = run(Example08SheetToFrame.class);
        assertOk(result);
        assertLine(result, "  bolt  qty 9007199254740992  @ 0.25");
        assertLine(result, "total units = 9007199254741017");
    }

    @Test
    void s08SumsMoneyBackedCellsWithoutRounding() throws Exception {
        Path path = fixture(MESSY);
        var workbook = GbXlsx.open(path);
        workbook.set("Clean", "B2", Money.of("USD", "9007199254740.993"));
        workbook.set("Clean", "B3", 0.5);
        workbook.save(path);
        var result = run(Example08SheetToFrame.class);
        assertOk(result);
        assertLine(result, "  bolt  qty 9007199254740.993  @ 0.25");
        assertLine(result, "total units = 9007199254746.493");
    }

    @Test
    void s08V01SumReportsSkippedAndAllAbsentQuantities() throws Exception {
        var blank2 = new Patch(CLEAN, numeric("B2", "10"), "");
        fixture(MESSY, blank2);
        var result = run(Example08SheetToFrame.class);
        assertEquals(0, result.status());
        assertEquals(warning(S08, "28:26", 3, 2), result.stderr());
        assertLine(result, "  bolt  qty unknown  @ 0.25");
        assertLine(result, "total units = 25");

        fixture(MESSY, blank2, new Patch(CLEAN, numeric("B3", "20"), ""),
                new Patch(CLEAN, numeric("B4", "5"), ""));
        result = run(Example08SheetToFrame.class);
        assertEquals(0, result.status());
        assertEquals("warning: sum has nothing to work with: all 3 values are absent, so the answer is `unknown` at "
                + S08 + ":28:26 [2111]\n", result.stderr());
        assertLine(result, "total units = unknown");
    }

    @Test
    void s08V02BadQuantityAbortsAfterPrintingRows() throws Exception {
        fixture(MESSY, new Patch(CLEAN, numeric("B2", "10"), text("B2", "ten")));
        var result = run(Example08SheetToFrame.class);
        assertEquals(1, result.status());
        assertEquals("runtime error at " + S08 + ":28:26: sum expects a numeric array; element 0 is a string\n",
                result.stderr());
        assertLine(result, "  bolt  qty ten  @ 0.25");
        assertTrue(result.stdout().endsWith("  washer  qty 5  @ 0.05\n\n"));
    }

    @Test
    void xgtAndS09V02TotalsAreIndependentAndWarningsKeepTheirSite() throws Exception {
        fixture(MESSY, new Patch(REPORT, numeric("B11", "340"), numeric("B11", "339")));
        var grid = run(XlsxGridTest.class);
        var recipe = run(Example09MessySheet.class);
        assertOk(grid);
        assertOk(recipe);
        assertLine(grid, "sum of Q1 Units   = 340");
        assertLine(grid, "sheet's TOTAL row = 339");
        assertLine(recipe, "sum of extracted Q1 Units = 340");
        assertLine(recipe, "the sheet's own TOTAL row = 339");

        fixture(MESSY, new Patch(REPORT, numeric("B6", "120"), ""));
        grid = run(XlsxGridTest.class);
        recipe = run(Example09MessySheet.class);
        assertEquals(0, grid.status());
        assertEquals(0, recipe.status());
        assertEquals(warning(XGT, "73:32", 4, 3), grid.stderr());
        assertEquals(warning(S09, "51:40", 4, 3), recipe.stderr());
        assertLine(grid, "sum of Q1 Units   = 220");
        assertLine(recipe, "sum of extracted Q1 Units = 220");
    }

    @Test
    void xgtV03MissingCleanFailsAfterSecondTableAndBeforeNoMatchReport() throws Exception {
        fixture(MESSY, new Patch(WORKBOOK, "name=\"Clean\"", "name=\"Other\""));
        var result = run(XlsxGridTest.class);
        assertEquals(1, result.status());
        assertEquals("runtime error at stdlib/grid.bas:62:9: xlsx: no such sheet: Clean\n", result.stderr());
        assertTrue(result.stdout().endsWith("second table rows:    3\n\n== a clean sheet needs no spec at all ==\n"));
        var clean = run(Example08SheetToFrame.class);
        assertEquals(1, clean.status());
        assertEquals(result.stderr(), clean.stderr());
        assertEquals("", clean.stdout());
    }

    @Test
    void xgtV01UnmatchedAdjustmentsPrecedesMissingClean() throws Exception {
        fixture(MESSY, new Patch(REPORT, ">Adjustments<", ">Fees<"),
                new Patch(WORKBOOK, "name=\"Clean\"", "name=\"Other\""));
        var result = run(XlsxGridTest.class);
        assertEquals(1, result.status());
        assertEquals("runtime error at stdlib/frame.bas:82:9: keys: argument must be a record\n", result.stderr());
        assertTrue(result.stdout().endsWith("== anchoring by content, not row number ==\n"));
    }

    @Test
    void xctV02TextAndNumericRateCellsStraddleInferenceBoundaryDifferently() throws Exception {
        var old = numeric("C2", "0.0475");
        fixture(TAPES, new Patch(CLEAN, old, text("C2", "1.00000000000000001")));
        var exact = run(XlsxConsolidateTest.class);
        assertOk(exact);
        assertLine(exact, "  CU_B.rate: inferred whole (a value exceeds 1, which no fraction rate can)");
        assertLine(exact, "  B-200 -> 1%");
        assertLine(exact, "  CU_B.rate: scale declared as fraction");

        fixture(TAPES, new Patch(CLEAN, old, numeric("C2", "1.00000000000000001")));
        var binary = run(XlsxConsolidateTest.class);
        assertOk(binary);
        assertLine(binary, "  B-200 -> 100%");
        assertLine(binary, "  CU_B  B-200  balance 1500  rate 1");

        fixture(TAPES, new Patch(CLEAN, old, text("C2", "0.99999999999999999")));
        var under = run(Example10ConsolidateManySheets.class);
        assertOk(under);
        assertLine(under, "  CU_B  B-200  balance 1500  rate 0.99999999999999999");
    }

    @Test
    void xctV02InexactPercentRoundingMatchesNativeSignedBoundary() throws Exception {
        var old = numeric("C2", "0.0475");
        for (var replacement : List.of(numeric("C2", "9223372036854775808"), text("C2", "9223372036854775807"))) {
            fixture(TAPES, new Patch(CLEAN, old, replacement));
            var result = run(XlsxConsolidateTest.class);
            assertOk(result);
            assertLine(result, "  CU_B  B-200  balance 1500  rate 9.223372036854776e+16");
            assertLine(result, "  B-200 -> -9223372036854776%");
        }
    }

    @Test
    void xctV02MissingOptionalRateIsPrintedBeforeRoundingRefusal() throws Exception {
        fixture(TAPES, new Patch(REPORT, text("C1", "Int Rate"), text("C1", "Other")));
        var result = run(XlsxConsolidateTest.class);
        var brief = run(Example10ConsolidateManySheets.class);
        assertEquals(1, result.status());
        assertEquals("runtime error at " + XCT + ":69:39: round expects a number\n", result.stderr());
        assertLine(result, "  CU_A  A-100  balance 150000  rate unknown");
        assertTrue(result.stdout().endsWith("== every rate is now on ONE scale, whatever the tape wrote ==\n"));
        assertOk(brief);
        assertLine(brief, "  CU_A  A-100  balance 150000  rate unknown");
    }

    @Test
    void s10V02SupplyingRequiredBalanceAcceptsAllWithoutChangingLiteralNote() throws Exception {
        String fourth = "xl/worksheets/sheet4.xml";
        fixture(TAPES, new Patch(fourth, text("A1", "Loan #"), text("A1", "Loan #") + text("B1", "Balance")),
                new Patch(fourth, text("A2", "D-400"), text("A2", "D-400") + numeric("B2", "100")));
        var result = run(Example10ConsolidateManySheets.class);
        assertOk(result);
        assertLine(result, "ok       = true   (false: a source was rejected)");
        assertLine(result, "accepted = CU_A, CU_B, CU_C, CU_D");
        assertLine(result, "rejected = ");
        assertLine(result, "  CU_D  D-400  balance 100  rate 0.07");
    }

    @Test
    void missingAndNonZipWorkbooksRefuseBeforeOutputForEveryEntry() throws Exception {
        var entries = List.of(
                new Entry(XGT, XlsxGridTest.class, MESSY, 25), new Entry(XCT, XlsxConsolidateTest.class, TAPES, 25),
                new Entry(S08, Example08SheetToFrame.class, MESSY, 11), new Entry(S09, Example09MessySheet.class, MESSY, 12),
                new Entry(S10, Example10ConsolidateManySheets.class, TAPES, 12));
        for (var entry : entries) {
            var result = run(entry.type());
            assertRefusal(result, entry, "xlsx.open: cannot read " + entry.fixture());
        }
        for (String fixture : List.of(MESSY, TAPES)) {
            Path path = root.resolve(fixture);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "not a zip");
        }
        for (var entry : entries) {
            var result = run(entry.type());
            assertRefusal(result, entry, "xlsx: not a ZIP container (no end-of-central-directory record)");
        }
    }

    private static String warning(String source, String location, int all, int present) {
        return "warning: sum skipped 1 absent value of " + all + ", so the answer is over the " + present
                + " that are present -- wrap the list in present() to say you meant that at "
                + source + ":" + location + " [2111]\n";
    }

    private static void assertRefusal(Result result, Entry entry, String message) {
        assertEquals(1, result.status());
        assertEquals("", result.stdout());
        assertEquals("runtime error at " + entry.source() + ":" + entry.line() + ":3: " + message + "\n", result.stderr());
    }

    private static void assertOk(Result result) {
        assertEquals(0, result.status(), result.stderr());
        assertEquals("", result.stderr());
    }

    private static void assertLine(Result result, String line) {
        assertTrue(result.stdout().lines().anyMatch(line::equals), () -> "Missing line: " + line + "\n" + result.stdout());
    }

    private Path fixture(String relative, Patch... patches) throws IOException {
        Path output = root.resolve(relative);
        Files.createDirectories(output.getParent());
        try (var original = new ZipFile(REPO.resolve(relative).toFile());
             var changed = new ZipOutputStream(Files.newOutputStream(output))) {
            for (var entry : original.stream().toList()) {
                byte[] data;
                try (var stream = original.getInputStream(entry)) {
                    data = stream.readAllBytes();
                }
                for (var patch : patches) {
                    if (!entry.getName().equals(patch.part())) continue;
                    var xml = new String(data, UTF_8);
                    int offset = xml.indexOf(patch.old());
                    assertTrue(offset >= 0 && offset == xml.lastIndexOf(patch.old()), patch.old());
                    data = xml.replace(patch.old(), patch.replacement()).getBytes(UTF_8);
                }
                changed.putNextEntry(new ZipEntry(entry.getName()));
                changed.write(data);
                changed.closeEntry();
            }
        }
        return output;
    }

    private Result run(Class<?> type) throws Exception {
        Path classes = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path cwd = root;
        var before = files(cwd);
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(argument -> argument.startsWith("-javaagent:") && argument.contains("org.jacoco.agent"))
                .forEach(command::add);
        command.addAll(List.of("-cp", classes.toString(), type.getName(), "ignored"));
        var process = new ProcessBuilder(command).directory(cwd.toFile());
        process.environment().remove("JDK_JAVA_OPTIONS");
        var child = process.start();
        if (!child.waitFor(15, TimeUnit.SECONDS)) {
            child.destroyForcibly();
            fail("Timed out running " + type.getName());
        }
        var result = new Result(child.exitValue(), new String(child.getInputStream().readAllBytes(), UTF_8),
                new String(child.getErrorStream().readAllBytes(), UTF_8));
        var after = files(cwd);
        assertEquals(before.keySet(), after.keySet());
        before.forEach((p, bytes) -> assertArrayEquals(bytes, after.get(p), p.toString()));
        return result;
    }

    private static Map<Path, byte[]> files(Path cwd) throws IOException {
        var result = new HashMap<Path, byte[]>();
        try (var walk = Files.walk(cwd)) {
            for (var path : walk.filter(Files::isRegularFile).toList()) result.put(path, Files.readAllBytes(path));
        }
        return result;
    }

    private static String numeric(String ref, String value) {
        return "<c r=\"" + ref + "\"><v>" + value + "</v></c>";
    }

    private static String text(String ref, String value) {
        return "<c r=\"" + ref + "\" t=\"inlineStr\"><is><t>" + value + "</t></is></c>";
    }

    private record Patch(String part, String old, String replacement) {}
    private record Result(int status, String stdout, String stderr) {}
    private record Entry(String source, Class<?> type, String fixture, int line) {}
}
