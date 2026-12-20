package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.MathContext;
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
    void tryOpenWithMissingScratchDirectoryEmitsLocatedCopyError() throws Exception {
        Path repo = Path.of(System.getProperty("gbasic.repo.root"));
        Path scratch = tmp.resolve("missing");
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", repo.resolve("java/target/classes").toString(), XlsxTryOpenTest.class.getName(),
                scratch.toString()).directory(repo.toFile());
        for (String key : List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS")) {
            builder.environment().remove(key);
        }
        var child = builder.start();
        assertArrayEquals(new byte[0], child.getInputStream().readAllBytes());
        assertEquals("runtime error at examples/xlsx_try_open_test.bas:24:5: could not copy file: "
                        + "examples/fixtures/xlsx/basic.xlsx -> " + scratch.resolve("good.xlsx") + "\n",
                new String(child.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals(1, child.waitFor());
        assertFalse(Files.exists(scratch));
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
    void formulaMatrixPreservesDecimalResultsThroughRecalcAndSave() throws IOException {
        var wb = XlsxWorkbook.open(fixtures.resolve("basic.xlsx"));
        String sheet = "Ledger";
        BigDecimal money = new BigDecimal("1.000001");
        BigDecimal fraction = new BigDecimal("0.200000000000000001");
        BigDecimal large = new BigDecimal("123456789012345678901234567890123456789");
        BigDecimal power = money.pow(1001);
        assertEquals(new BigDecimal("1.001001500666708091584834994213335"), power.round(MathContext.DECIMAL128));
        wb.set(sheet, "B2", Money.of("USD", money.toPlainString()));
        wb.set(sheet, "B3", fraction);
        wb.set(sheet, "Z1", "  aBc   ABc  ");
        wb.set(sheet, "Z2", new BigDecimal("0.53125"));
        wb.set(sheet, "Z3", new BigDecimal("0.500015625"));
        wb.set(sheet, "Z4", large.multiply(large));
        wb.set(sheet, "Z5", large);
        wb.set(sheet, "Z6", new BigDecimal("1.000000000000000001"));
        wb.set(sheet, "Z7", money);

        var cases = List.of(
                formula("+B2", money), formula("-B3", fraction.negate()),
                formula("(B2+B3)%", money.add(fraction).movePointLeft(2)),
                formula("B2-B3", money.subtract(fraction)), formula("B2*B3", money.multiply(fraction)),
                formula("B3/B2", fraction.divide(money, MathContext.DECIMAL128)),
                formula("Z4/Z5", large), formula("B2^1001", power),
                formula("B2^-1001", BigDecimal.ONE.divide(power, MathContext.DECIMAL128)),
                numeric("B2^0", "1"), formula("0^-1", "#NUM!"), formula("1^1000000000", "#NUM!"),
                formula("B2>B3", true), formula("B2>=B2", true), formula("B3<B2", true),
                formula("B2<=B3", false), formula("Z6=1", false), formula("Z6<>1", true),
                formula("B2&\" USD\"", "1.000001 USD"), formula("'Ledger'!B2", money),
                formula("IF(B2>B3,B2,B3)", money), formula("IFERROR(B2/0,B3)", fraction),
                numeric("LEN(B2)", "8"), formula("LEFT(B2,3)", "1.0"),
                formula("RIGHT(B2,2)", "01"), formula("MID(B2,2,3)", ".00"),
                numeric("FIND(\"1\",B2,2)", "8"), numeric("SEARCH(\"abc\",Z1)", "3"),
                formula("TRIM(Z1)", "aBc ABc"), formula("SUBSTITUTE(B2,\"1\",\"9\",2)", "1.000009"),
                formula("REPLACE(B2,1,1,\"9\")", "9.000001"), formula("REPT(B2,2)", "1.0000011.000001"),
                formula("UPPER(Z1)", "  ABC   ABC  "), formula("LOWER(Z1)", "  abc   abc  "),
                formula("PROPER(Z1)", "  Abc   Abc  "), formula("EXACT(B2,\"1.000001\")", true),
                formula("CHAR(64+B2)", "A"), numeric("CODE(B2)", "49"),
                formula("VALUE(B3&\"\")", fraction), formula("T(B2)", ""), formula("T(Z1)", "  aBc   ABc  "),
                formula("SQRT(Z7*Z7)", money), formula("SQRT(Z4)", large),
                formula("SQRT(Z7)", money.sqrt(MathContext.DECIMAL128)),
                approximate("EXP(Z7)", "2.718284546742232835773"),
                approximate("LN(Z7)", "0.000000999999500000333333083333533333"),
                approximate("LOG10(Z7)", "0.0000004342942647561556"),
                approximate("LOG(Z7,2)", "0.000001442694319541923861067"),
                approximate("Z7^0.5", "1.000000499999875000062499960937527"),
                approximate("POWER(Z7,0.5)", "1.000000499999875000062499960937527"),
                formula("B2^0.5", "#VALUE!"), formula("(B2+0)^0.5", "#VALUE!"),
                formula("POWER(B2,0.5)", "#VALUE!"), formula("SQRT(B2)", "#VALUE!"),
                formula("EXP(B2)", "#VALUE!"), formula("LN(SUM(B2:B2))", "#VALUE!"),
                formula("LOG10(ABS(B2))", "#VALUE!"), formula("LOG(2,B2)", "#VALUE!"),
                formula("POWER(B2,2001)", money.pow(2001)),
                numeric("INT(-B2)", "-2"), numeric("TRUNC(B3,18)", "0.200000000000000001"),
                numeric("ROUND(B3,17)", "0.2"), formula("MOD(B2,B3)", money.remainder(fraction)),
                numeric("SIGN(-B3)", "-1"), numeric("PI()", "3.141592653589793238462643383279503"),
                formula("CEILING.MATH(B2,B3)", fraction.multiply(new BigDecimal("6"))),
                formula("FLOOR.MATH(B2,B3)", fraction.multiply(new BigDecimal("5"))),
                formula("SUM(B2:B3)", money.add(fraction)), formula("PRODUCT(B2:B3)", money.multiply(fraction)),
                formula("AVERAGE(B2:B3)", money.add(fraction).divide(BigDecimal.valueOf(2))),
                numeric("COUNT(B2:B3)", "2"), formula("MIN(B2:B3)", fraction), formula("MAX(B2:B3)", money),
                formula("SUMPRODUCT(B2:B3,B2:B3)", money.multiply(money).add(fraction.multiply(fraction))),
                formula("ABS(-B3)", fraction), numeric("HOUR(Z2)", "12"), numeric("MINUTE(Z2)", "45"),
                numeric("SECOND(Z3)", "1"), numeric("TIME(12,45,0)", "0.53125"),
                formula("TIME(0,0,1)", BigDecimal.ONE.divide(new BigDecimal("86400"), MathContext.DECIMAL128)));

        wb.set(sheet, "AA1", "replace me");
        wb.setFormula(sheet, "AA1", "=0");
        assertDecimal("0", wb.evaluate(sheet, "AA1"));
        assertThrows(IllegalArgumentException.class, () -> wb.setFormula(sheet, "AA1", " = "));
        for (int i = 0; i < cases.size(); i++) {
            FormulaControl control = cases.get(i);
            String address = "AA" + (i + 1);
            wb.setFormula(sheet, address, control.expression());
            control.check(wb.evaluate(sheet, address));
        }

        wb.recalc(sheet);
        Path saved = tmp.resolve("decimal-formulas.xlsx");
        wb.save(saved);
        var reopened = XlsxWorkbook.open(saved);
        for (int i = 0; i < cases.size(); i++) {
            FormulaControl control = cases.get(i);
            var cell = reopened.cell(sheet, "AA" + (i + 1));
            assertEquals(control.expression(), cell.formula());
            control.check(cell.value());
        }
        assertEquals(power.toPlainString(), GbPrint.format(reopened.cell(sheet, "AA8").value()));
        assertEquals("\"1.000001\"", GbPrint.quoteScalar(reopened.cell(sheet, "B2").value()));
        assertEquals(0, reopened.recalc(sheet).changed());
    }

    private record FormulaControl(String expression, Object expected, BigDecimal tolerance) {
        void check(Object actual) {
            if (expected instanceof BigDecimal decimal) {
                if (tolerance == null) {
                    assertEquals(0, decimal.compareTo(assertInstanceOf(BigDecimal.class, actual, expression)), expression);
                } else {
                    BigDecimal observed = new BigDecimal(assertInstanceOf(Number.class, actual, expression).toString());
                    assertTrue(observed.subtract(decimal).abs().compareTo(tolerance) <= 0,
                            () -> expression + " expected " + decimal + ", observed " + observed);
                }
            } else {
                assertEquals(expected, actual, expression);
            }
        }
    }

    private static FormulaControl formula(String expression, Object expected) {
        return new FormulaControl(expression, expected, null);
    }

    private static FormulaControl numeric(String expression, String expected) {
        return formula(expression, new BigDecimal(expected));
    }

    private static FormulaControl approximate(String expression, String expected) {
        return new FormulaControl(expression, new BigDecimal(expected), new BigDecimal("1e-15"));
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
