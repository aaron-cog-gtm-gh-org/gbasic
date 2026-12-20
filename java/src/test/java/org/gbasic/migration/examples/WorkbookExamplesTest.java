package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class WorkbookExamplesTest {
    @TempDir Path tmp;
    private final Path fixtures = WorkbookExample.DEFAULT_FIXTURES;

    @Test
    void recalcGolden() throws IOException {
        assertStdout("examples/xlsx_recalc_test.bas", ignored -> XlsxRecalcTest.run(fixtures, tmp, System.out));
        assertFalse(Files.exists(tmp.resolve("tmp_xlsx_recalc.xlsx")));
    }

    @Test
    void sharedFormulaGolden() throws IOException {
        assertStdout("examples/xlsx_shared_formula_test.bas", XlsxSharedFormulaTest::main);
    }

    @Test
    void textmathGolden() throws IOException {
        assertStdout("examples/xlsx_textmath_test.bas", XlsxTextmathTest::main);
    }

    @Test
    void tryOpenGolden() throws IOException {
        assertStdout("examples/xlsx_try_open_test.bas", XlsxTryOpenTest::main, tmp.toString());
        assertArrayEquals(Files.readAllBytes(fixtures.resolve("basic.xlsx")),
                Files.readAllBytes(tmp.resolve("nested/deep.xlsx")));
        assertArrayEquals("PK\u0003\u0004 then nothing that follows it".getBytes(StandardCharsets.UTF_8),
                Files.readAllBytes(tmp.resolve("truncated.xlsx")));
    }

    @Test
    void workbookRecalcGolden() throws IOException {
        assertStdout("examples/xlsx_workbook_recalc_test.bas",
                ignored -> XlsxWorkbookRecalcTest.run(fixtures, tmp, System.out));
        assertFalse(Files.exists(tmp.resolve("tmp_xlsx_wbrecalc.xlsx")));
    }

    @Test
    void writeGolden() throws IOException {
        assertStdout("examples/xlsx_write_test.bas", ignored -> XlsxWriteTest.run(fixtures, tmp, System.out));
        assertFalse(Files.exists(tmp.resolve("tmp_xlsx_roundtrip.xlsx")));
        assertFalse(Files.exists(tmp.resolve("tmp_xlsx_edited.xlsx")));
    }

    @Test
    void moneyAndDecimalSumStaysExactAfterReopening() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("basic.xlsx"));
        wb.set("Ledger", "B2", Money.of("USD", "0.10"));
        wb.set("Ledger", "B3", Money.of("USD", "0.20"));
        Path source = tmp.resolve("money.xlsx");
        wb.save(source);

        var reopened = XlsxWorkbook.open(source);
        assertEquals("SUM(B2:B3)", reopened.cell("Ledger", "B5").formula());
        assertEquals(new BigDecimal("0.3"), reopened.evaluate("Ledger", "B5"));
        reopened.recalc("Ledger");
        reopened.save(source);
        var recalculated = XlsxWorkbook.open(source);
        assertEquals(new BigDecimal("0.3"), recalculated.cell("Ledger", "B5").value());
        assertEquals(0, recalculated.recalc("Ledger").changed());

        recalculated.set("Ledger", "B2", new BigDecimal("0.100000000000000001"));
        assertEquals(new BigDecimal("0.300000000000000001"), recalculated.evaluate("Ledger", "B5"));
    }

    @Test
    void recalcUsesEditedInputsAndKeepsCycleCaches() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("basic.xlsx"));
        wb.set("Ledger", "B2", new BigDecimal("10.25"));
        assertEquals(new XlsxWorkbook.Recalc(2, 2, 0, 0), wb.recalc("Ledger"));
        assertDecimal("-89", wb.cell("Ledger", "B5").value());
        assertDecimal("-178", wb.cell("Ledger", "D7").value());
        var before = wb.cell("Circular", "A1").value();
        assertEquals(new XlsxWorkbook.Recalc(1, 0, 2, 0), wb.recalc("Circular"));
        assertEquals(before, wb.cell("Circular", "A1").value());
        assertDecimal("15", wb.evaluate("Circular", "B2"));
    }

    @Test
    void sharedContinuationComputesFromTheTranslatedInput() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("shared.xlsx"));
        wb.set("Filled", "A6", 9);
        assertDecimal("60", wb.cell("Filled", "C6").value());
        assertDecimal("90", wb.evaluate("Filled", "C6"));
        assertEquals("A6&\"A1\"", wb.cell("Filled", "D6").formula());
        assertEquals("$A6+A$1", wb.cell("Filled", "E6").formula());
        assertEquals("SUM(A6:A7)", wb.cell("Filled", "F6").formula());
        var target = tmp.resolve("shared.xlsx");
        assertTrue(wb.recalc("Filled").changed() > 0);
        wb.save(target);
        var reopened = XlsxWorkbook.open(target);
        assertDecimal("90", reopened.cell("Filled", "C6").value());
        assertEquals("A6*$B$1", reopened.cell("Filled", "C6").formula());
    }

    @Test
    void reportsDisagreementsAndDistinguishesMissingAndEmptyCells() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("textmath.xlsx"));
        String sheet = wb.sheets().get(0);
        wb.set(sheet, "A3", "abc");
        wb.set(sheet, "D67", "new label without cached result");
        var output = new ByteArrayOutputStream();
        XlsxTextmathTest.report(wb, new PrintStream(output, true, StandardCharsets.UTF_8));
        String result = output.toString(StandardCharsets.UTF_8);
        assertTrue(result.contains("  disagree  E3  LEFT(A3,6)\n      computed=abc  cached=Widget  blocked_by=\n"));
        assertTrue(result.contains("  MID past end = \n"));
        assertTrue(result.contains("  new label without cached result = (empty)\n"));
    }

    @Test
    void badContainersShareTheRaisingVerdictAndMissingPathGetsItsOwnReason() throws IOException {
        Path invalid = Files.writeString(tmp.resolve("bad.xlsx"), "PK");
        var failure = XlsxWorkbook.tryOpen(invalid);
        assertFalse(failure.ok());
        assertNull(failure.workbook());
        assertEquals(assertThrows(IOException.class, () -> XlsxWorkbook.open(invalid)).getMessage(), failure.message());
        Path missing = tmp.resolve("missing.xlsx");
        assertEquals("xlsx.try_open: cannot read " + missing, XlsxWorkbook.tryOpen(missing).message());
        assertEquals("xlsx.open: cannot read " + missing,
                assertThrows(IOException.class, () -> XlsxWorkbook.open(missing)).getMessage());
        assertThrows(IllegalArgumentException.class, () -> XlsxTryOpenTest.main(new String[0]));
    }

    @Test
    void walksAdditionalDirectoryLevels() throws IOException {
        Path level = Files.createDirectories(tmp.resolve("preexisting/deeper"));
        Files.copy(fixtures.resolve("basic.xlsx"), level.resolve("extra.xlsx"));
        var output = new ByteArrayOutputStream();
        XlsxTryOpenTest.run(fixtures, tmp, new PrintStream(output, true, StandardCharsets.UTF_8));
        assertTrue(output.toString(StandardCharsets.UTF_8).endsWith("walked 6 files across 2 levels, opened 3\n"));
    }

    @Test
    void opensTheZipBeforeParsingIndividualWorksheets() throws IOException {
        Path corrupted = tmp.resolve("malformed-worksheet.xlsx");
        try (var original = new ZipFile(fixtures.resolve("basic.xlsx").toFile());
             var output = new ZipOutputStream(Files.newOutputStream(corrupted))) {
            var entries = original.entries();
            while (entries.hasMoreElements()) {
                ZipEntry part = entries.nextElement();
                output.putNextEntry(new ZipEntry(part.getName()));
                try (var data = original.getInputStream(part)) {
                    if (part.getName().equals("xl/worksheets/sheet1.xml")) {
                        output.write("<worksheet>".getBytes(StandardCharsets.UTF_8));
                    } else {
                        data.transferTo(output);
                    }
                }
                output.closeEntry();
            }
        }
        var attempt = XlsxWorkbook.tryOpen(corrupted);
        assertTrue(attempt.ok());
        assertEquals(4, attempt.workbook().sheets().size());
        assertEquals("xlsx: sheet part is not well-formed XML",
                assertThrows(IllegalArgumentException.class,
                        () -> attempt.workbook().cell("Ledger", "B2")).getMessage());
    }

    @Test
    void workbookRecalcReadsExternalCachedValuesUntilCrossSheetRecalc() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("chain.xlsx"));
        wb.set("Inputs", "A1", 12);
        assertEquals(new XlsxWorkbook.Recalc(2, 1, 0, 0), wb.recalc("Out"));
        assertDecimal("21", wb.cell("Out", "A1").value());
        assertEquals(new XlsxWorkbook.Recalc(4, 4, 2, 0), wb.recalc());
        assertDecimal("25", wb.cell("Out", "A1").value());
        assertDecimal("41", wb.cell("Out", "B1").value());
        assertDecimal("36", wb.cell("Cycle", "B1").value());
        assertEquals(new XlsxWorkbook.Recalc(4, 0, 2, 0), wb.recalc());
    }

    @Test
    void writeRefusesFormulaOverlayAndPreservesOpaqueParts() throws IOException {
        var original = XlsxWorkbook.open(fixtures.resolve("basic.xlsx"));
        var wb = XlsxWorkbook.open(fixtures.resolve("basic.xlsx"));
        assertEquals("xlsx.set: refusing to overwrite a formula cell; the formula would recalculate and revert the value",
                assertThrows(IllegalArgumentException.class, () -> wb.set("Ledger", "B5", 0)).getMessage());
        assertEquals(List.of(), WorkbookExample.partDiff(original, wb));
        wb.set("Ledger", "A1", " <new & exact> ");
        wb.set("Ledger", "B6", false);
        Path target = tmp.resolve("edited.xlsx");
        wb.save(target);
        var reopened = XlsxWorkbook.open(target);
        assertEquals(" <new & exact> ", reopened.cell("Ledger", "A1").value());
        assertEquals(false, reopened.cell("Ledger", "B6").value());
        assertEquals("SUM(B2:B3)", reopened.cell("Ledger", "B5").formula());
        assertDecimal("1151.25", reopened.cell("Ledger", "B5").value());
        assertEquals(List.of("xl/worksheets/sheet1.xml"), WorkbookExample.partDiff(original, reopened));
    }

    private static void assertDecimal(String expected, Object actual) {
        assertEquals(new BigDecimal(expected).stripTrailingZeros(), actual);
    }
}
