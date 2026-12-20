package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.gbasic.migration.examples.xlsx_cookbook.Example13MakingAWorkbook;
import org.gbasic.migration.examples.xlsx_cookbook.Example14AReadableReport;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class XlsxWorkbooksBatchTest {

    // --- Golden-file tests for all 7 programs in wave-0-27-workbooks ---

    @Test
    void ex13V01_makingAWorkbookMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/13_making_a_workbook.bas",
                Example13MakingAWorkbook::main);
    }

    @Test
    void ex14V01_readableReportMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/14_a_readable_report.bas",
                Example14AReadableReport::main);
    }

    @Test
    void xcsV01_crosssheetTestMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_crosssheet_test.bas",
                XlsxCrosssheetTest::main);
    }

    @Test
    void xftV01_formulaTestMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_formula_test.bas",
                XlsxFormulaTest::main);
    }

    @Test
    void xmsV01_macroSheetTestMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_macro_sheet_test.bas",
                XlsxMacroSheetTest::main);
    }

    @Test
    void xmtV01_modernTestMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_modern_test.bas",
                XlsxModernTest::main);
    }

    @Test
    void xrtV01_readTestMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_read_test.bas",
                XlsxReadTest::main);
    }

    // --- Branch, edge-case, and error-path tests derived from specs ---

    @Test
    void ex13V02AndV03_workbookPersistenceAndSheetErrors(@TempDir Path tmp) {
        GbXlsx wb = GbXlsx.create("Summary");
        wb.addSheet("Notes");
        wb.set("Summary", "A2", GbDateTime.date(LocalDate.of(2026, 11, 13), GbDateTime.Precision.DAY));
        wb.set("Summary", "B2", 412);
        wb.set("Summary", "B3", 398);
        wb.set("Summary", "C2", Money.of("USD", "18240.50"));
        wb.set("Summary", "D2", 0.031, GbXlsx.CellStyleOptions.format("0.0%"));
        wb.setFormula("Summary", "B4", "SUM(B2:B3)");
        wb.set("Notes", "A1", "Counted by the Tuesday team");

        GbXlsx.RecalcResult recalc = wb.recalc();
        assertEquals(1, recalc.evaluated());
        assertEquals(1, recalc.changed());
        assertEquals(0, recalc.circular());

        Path saved = tmp.resolve("summary.xlsx");
        wb.save(saved);
        GbXlsx back = GbXlsx.open(saved);
        assertEquals("810", GbPrint.format(back.cell("Summary", "B4").value()));
        assertEquals("2026-11-13", GbPrint.format(back.cell("Summary", "A2").value()));
        assertEquals("Counted by the Tuesday team", back.cell("Notes", "A1").value());

        assertThrows(IllegalArgumentException.class, () -> wb.addSheet("Notes"));
        assertThrows(IllegalArgumentException.class, () -> wb.addSheet(""));
        assertThrows(IllegalArgumentException.class, () -> GbXlsx.create(""));
        assertThrows(IllegalArgumentException.class, () -> wb.set("Summary", "A1", "a\0b"));
    }

    @Test
    void ex14V02AndV03_reportLayoutStylesAndValidation(@TempDir Path tmp) {
        String usd = "#,##0.00 \"USD\"";
        GbXlsx wb = GbXlsx.create("Invoices");
        wb.set("Invoices", "A1", "Supplier", GbXlsx.CellStyleOptions.boldAndFill(true, "D9D9D9"));
        wb.set("Invoices", "C2", Money.of("USD", "1840.00"));
        wb.set("Invoices", "C3", Money.of("USD", "312.40"));
        wb.set("Invoices", "C4", Money.of("USD", "5096.75"));
        wb.setFormula("Invoices", "C5", "SUBTOTAL(109,C2:C4)", GbXlsx.CellStyleOptions.formatAndBold(usd, true));
        wb.columnWidths("Invoices", List.of(22.0, 12.0, 14.0));
        wb.freeze("Invoices", 1, 0);
        wb.filter("Invoices", "A1:C4");

        assertEquals("7249.15", GbPrint.format(wb.evaluate("Invoices", "C5")));

        Path saved = tmp.resolve("invoices.xlsx");
        wb.save(saved);
        GbXlsx back = GbXlsx.open(saved);
        String sheetXml = back.part("xl/worksheets/sheet1.xml");
        assertNotNull(sheetXml);
        assertTrue(sheetXml.contains("<cols>"));
        assertTrue(sheetXml.contains("ySplit=\"1\""));
        assertTrue(sheetXml.contains("state=\"frozen\""));
        assertTrue(sheetXml.contains("<autoFilter ref=\"A1:C4\"/>"));

        String stylesXml = back.part("xl/styles.xml");
        assertNotNull(stylesXml);
        assertTrue(stylesXml.contains("<b/>"));
        assertTrue(stylesXml.contains("FFD9D9D9"));

        assertThrows(IllegalArgumentException.class,
                () -> wb.set("Invoices", "A2", "bad", GbXlsx.CellStyleOptions.boldAndFill(false, "ZZZ")));
        assertThrows(IllegalArgumentException.class, () -> wb.freeze("Invoices", -1, 0));
        assertThrows(IllegalArgumentException.class, () -> wb.filter("Invoices", ""));
    }

    @Test
    void xcsV02AndV03_crosssheetLookupAndExternalRefRefusal() {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/crosssheet.xlsx");
        assertEquals("missing", wb.evaluate("Calc", "A14"));
        assertEquals(6L, wb.evaluate("Calc", "A11"));
        assertEquals(20.4, wb.evaluate("Calc", "A12"));

        GbXlsx ext = GbXlsx.create("S1");
        ext.setFormula("S1", "A1", "[4]CurveFetch!$D$8");
        GbXlsx.CheckResult check = ext.check("S1");
        assertEquals(1, check.unsupported());
        assertEquals("unsupported", check.notes().get(0).verdict());
    }

    @Test
    void xftV02AndV03_formulaCheckCircularAndRounding() {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/basic.xlsx");
        GbXlsx.CheckResult r = wb.check("Formulas");
        assertEquals(17, r.agree());
        assertEquals(0, r.disagree());
        assertEquals(1, r.volatileSkipped());
        assertEquals(1, r.unsupported());
        assertEquals(2, r.notes().size());
        assertEquals("volatile", r.notes().get(0).verdict());
        assertEquals("unsupported", r.notes().get(1).verdict());

        GbXlsx.RecalcResult circ = wb.recalc("Circular");
        assertEquals(2, circ.circular());

        GbXlsx rnd = GbXlsx.create("R");
        rnd.setFormula("R", "A1", "ROUND(2.5,0)");
        rnd.setFormula("R", "A2", "ROUND(-2.5,0)");
        assertEquals(3L, rnd.evaluate("R", "A1"));
        assertEquals(-3L, rnd.evaluate("R", "A2"));
    }

    @Test
    void xmsV02AndV03_partlessSheetWriteAndAbsentSheetRefusal() {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/macro_sheet.xlsx");
        assertEquals(0, wb.cells("Module1").size());
        assertEquals(0, wb.cells("VBACode ").size());
        assertFalse(wb.dims("Module1").cells());

        IllegalArgumentException writeErr = assertThrows(IllegalArgumentException.class,
                () -> wb.set("Module1", "A1", 1));
        assertTrue(writeErr.getMessage().contains("no worksheet part"));

        IllegalArgumentException absentErr = assertThrows(IllegalArgumentException.class,
                () -> wb.cells("Nope"));
        assertTrue(absentErr.getMessage().contains("no such sheet: Nope"));
    }

    @Test
    void xmtV02AndV03_modernFunctionsOracle() {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/modern.xlsx");
        String sheet = wb.sheets().get(0);
        GbXlsx.CheckResult r = wb.check(sheet);
        assertEquals(62, r.agree());
        assertEquals(0, r.disagree());
        assertEquals(0, r.volatileSkipped());
        assertEquals(0, r.unsupported());
        assertTrue(r.notes().isEmpty());
    }

    @Test
    void xrtV02AndV03_vendorPartRoundTripAndSparseCell(@TempDir Path tmp) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/basic.xlsx");
        String vendorBefore = wb.part("xl/customData/vendor.xml");
        assertNotNull(vendorBefore);
        assertNull(wb.cell("Ledger", "C4"));

        Path out = tmp.resolve("roundtrip.xlsx");
        wb.save(out);
        assertTrue(Files.exists(out));
        GbXlsx reopened = GbXlsx.open(out);
        assertEquals(vendorBefore, reopened.part("xl/customData/vendor.xml"));
    }

    @Test
    void formulaEngineEdgeCasesAndAdditionalFunctions() {
        GbXlsx wb = GbXlsx.create("Edge");
        wb.set("Edge", "A1", 10);
        wb.set("Edge", "A2", -4.5);
        wb.set("Edge", "A3", "  Hello   World  ");
        wb.set("Edge", "A4", true);
        wb.set("Edge", "A5", LocalDate.of(2026, 1, 15));

        wb.setFormula("Edge", "B1", "AND(A1>0, A4)");
        wb.setFormula("Edge", "B2", "OR(A1<0, A4)");
        wb.setFormula("Edge", "B3", "NOT(FALSE)");
        wb.setFormula("Edge", "B4", "ABS(A2)");
        wb.setFormula("Edge", "B5", "INT(A2)");
        wb.setFormula("Edge", "B6", "LEN(TRIM(A3))");
        wb.setFormula("Edge", "B7", "UPPER(\"ab\") & LOWER(\"CD\")");
        wb.setFormula("Edge", "B8", "YEARFRAC(DATE(2026,1,15), DATE(2026,6,30), 1)");
        wb.setFormula("Edge", "B9", "WEEKDAY(A5, 3)");
        wb.setFormula("Edge", "B10", "SUBTOTAL(1, A1:A2)");
        wb.setFormula("Edge", "B11", "SUBTOTAL(4, A1:A2)");
        wb.setFormula("Edge", "B12", "SUBTOTAL(5, A1:A2)");
        wb.setFormula("Edge", "B13", "AGGREGATE(1, 0, A1:A2)");
        wb.setFormula("Edge", "B14", "AGGREGATE(4, 0, A1:A2)");
        wb.setFormula("Edge", "B15", "AGGREGATE(5, 0, A1:A2)");
        wb.setFormula("Edge", "B16", "ISERROR(1/0)");
        wb.setFormula("Edge", "B17", "IF(A1<=10, \"le\", \"gt\")");
        wb.setFormula("Edge", "B18", "IF(A1<>5, \"ne\", \"eq\")");

        assertEquals(true, wb.evaluate("Edge", "B1"));
        assertEquals(true, wb.evaluate("Edge", "B2"));
        assertEquals(true, wb.evaluate("Edge", "B3"));
        assertEquals(4.5, wb.evaluate("Edge", "B4"));
        assertEquals(-5L, wb.evaluate("Edge", "B5"));
        assertEquals(11L, wb.evaluate("Edge", "B6"));
        assertEquals("ABcd", wb.evaluate("Edge", "B7"));
        assertEquals(166.0 / 365.0, ((Number) wb.evaluate("Edge", "B8")).doubleValue(), 1e-12);
        assertEquals(BigDecimal.valueOf(166).divide(BigDecimal.valueOf(365), MathContext.DECIMAL128),
                wb.evaluate("Edge", "B8"));
        assertEquals(3L, wb.evaluate("Edge", "B9"));
        assertEquals(2.75, wb.evaluate("Edge", "B10"));
        assertEquals(10L, wb.evaluate("Edge", "B11"));
        assertEquals(-4.5, wb.evaluate("Edge", "B12"));
        assertEquals(2.75, wb.evaluate("Edge", "B13"));
        assertEquals(10L, wb.evaluate("Edge", "B14"));
        assertEquals(-4.5, wb.evaluate("Edge", "B15"));
        assertEquals(true, wb.evaluate("Edge", "B16"));
        assertEquals("le", wb.evaluate("Edge", "B17"));
        assertEquals("ne", wb.evaluate("Edge", "B18"));
    }

    @Test
    void moneyAndDecimalSumUsesExactBigDecimal(@TempDir Path tmp) {
        GbXlsx wb = GbXlsx.create("Money");
        wb.set("Money", "A1", Money.of("USD", "0.10"));
        wb.set("Money", "A2", Money.of("USD", "0.20"));
        wb.setFormula("Money", "A3", "SUM(A1:A2)");
        wb.setFormula("Money", "A4", "A1 + A2");
        wb.setFormula("Money", "A5", "SUM(A1:A2) = 0.3");
        wb.setFormula("Money", "A6", "A3 = 0.3");

        assertEquals("0.3", GbPrint.format(wb.evaluate("Money", "A3")));
        assertEquals("0.3", GbPrint.format(wb.evaluate("Money", "A4")));
        assertEquals(true, wb.evaluate("Money", "A5"));

        GbXlsx.RecalcResult r = wb.recalc();
        assertEquals(4L, r.changed());
        assertEquals(true, wb.evaluate("Money", "A6"));

        Path out = tmp.resolve("money_sum.xlsx");
        wb.save(out);
        GbXlsx reopened = GbXlsx.open(out);
        assertEquals("0.3", GbPrint.format(reopened.cell("Money", "A3").value()));
        assertEquals("0.3", GbPrint.format(reopened.evaluate("Money", "A3")));
        assertEquals(true, reopened.evaluate("Money", "A6"));
        assertEquals(4L, reopened.check("Money").agree());
        assertEquals(0L, reopened.check("Money").disagree());
    }

    @Test
    void exponentiationPreservesExactBigDecimalAndMoneyProvenance(@TempDir Path tmp) {
        GbXlsx wb = GbXlsx.create("Pow");
        wb.set("Pow", "B2", Money.of("USD", "4000000000000.000004"));
        wb.setFormula("Pow", "C1", "B2 - 4000000000000");
        wb.setFormula("Pow", "C2", "B2^1 - 4000000000000");
        wb.setFormula("Pow", "C3", "(B2 + 0)^1 - 4000000000000");
        wb.setFormula("Pow", "C4", "SUM(B2:B2)^1 - 4000000000000");
        wb.setFormula("Pow", "C5", "(B2^-1)^-1 - 4000000000000");
        wb.setFormula("Pow", "C6", "2^-2");
        wb.setFormula("Pow", "C7", "B2^0.5");
        wb.setFormula("Pow", "C8", "(B2 + 0)^0.5");
        wb.setFormula("Pow", "C9", "SUM(B2:B2)^0.5");
        wb.setFormula("Pow", "C10", "4^0.5");
        wb.setFormula("Pow", "C11", "SUM(B2:B2)+0");
        wb.setFormula("Pow", "C12", "EXP(ABS(C11))");

        Object expectedDiff = wb.evaluate("Pow", "C1");
        assertEquals(0.000004, ((Number) expectedDiff).doubleValue());
        assertEquals(new BigDecimal("0.000004"), expectedDiff);
        assertEquals(expectedDiff, wb.evaluate("Pow", "C2"));
        assertEquals(expectedDiff, wb.evaluate("Pow", "C3"));
        assertEquals(expectedDiff, wb.evaluate("Pow", "C4"));
        assertEquals(0.000004, ((Number) wb.evaluate("Pow", "C5")).doubleValue(), 1e-18);
        assertEquals(0.25, wb.evaluate("Pow", "C6"));
        assertEquals("#VALUE!", wb.evaluate("Pow", "C7"));
        assertEquals("#VALUE!", wb.evaluate("Pow", "C8"));
        assertEquals("#VALUE!", wb.evaluate("Pow", "C9"));
        assertEquals(2L, wb.evaluate("Pow", "C10"));

        wb.recalc();
        Path out = tmp.resolve("money_pow.xlsx");
        wb.save(out);
        GbXlsx reopened = GbXlsx.open(out);
        assertEquals(expectedDiff, reopened.evaluate("Pow", "C2"));
        assertEquals(expectedDiff, reopened.evaluate("Pow", "C3"));
        assertEquals(expectedDiff, reopened.evaluate("Pow", "C4"));
        assertEquals("#VALUE!", reopened.evaluate("Pow", "C7"));
        assertEquals("#VALUE!", reopened.evaluate("Pow", "C8"));
        assertEquals("#VALUE!", reopened.evaluate("Pow", "C9"));
        assertEquals("#VALUE!", reopened.evaluate("Pow", "C12"));
    }

    @Test
    void allSupportedOperatorsAndFunctionsMatchBigDecimalControlOnExactMoney() {
        MathContext mc = MathContext.DECIMAL128;
        BigDecimal base = new BigDecimal("4000000000000");
        BigDecimal b2 = new BigDecimal("4000000000000.000004");
        BigDecimal b3 = new BigDecimal("4000000000000.000008");

        GbXlsx wb = GbXlsx.create("Audit");
        wb.set("Audit", "A2", "k1");
        wb.set("Audit", "A3", "k2");
        wb.set("Audit", "B2", Money.of("USD", b2.toPlainString()));
        wb.set("Audit", "B3", Money.of("USD", b3.toPlainString()));
        wb.set("Audit", "B4", Money.of("USD", "3999999999999.999999"));

        List<Object[]> cases = List.of(
                new Object[]{"B2 + 0", b2},
                new Object[]{"B2 - 4000000000000", b2.subtract(base)},
                new Object[]{"B2 * 2 - 8000000000000", b2.multiply(BigDecimal.valueOf(2)).subtract(base.multiply(BigDecimal.valueOf(2)))},
                new Object[]{"B2 / 2 - 2000000000000", b2.divide(BigDecimal.valueOf(2)).subtract(base.divide(BigDecimal.valueOf(2)))},
                new Object[]{"1 / B2", BigDecimal.ONE.divide(b2, mc)},
                new Object[]{"B2^-1", BigDecimal.ONE.divide(b2, mc)},
                new Object[]{"DAYS(B4,4000000000000)", BigDecimal.valueOf(-1)},
                new Object[]{"ROUND(1.234,1+B4/4000000000000)", new BigDecimal("1.2")},
                new Object[]{"B2^1", b2},
                new Object[]{"B2^1 - 4000000000000", b2.subtract(base)},
                new Object[]{"+B2 - 4000000000000", b2.subtract(base)},
                new Object[]{"-B2 + 4000000000000", b2.negate().add(base)},
                new Object[]{"B2% - 40000000000", b2.movePointLeft(2).subtract(base.movePointLeft(2))},
                new Object[]{"SUM(B2:B2) - 4000000000000", b2.subtract(base)},
                new Object[]{"AVERAGE(B2:B3) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"MIN(B2:B3) - 4000000000000", b2.subtract(base)},
                new Object[]{"MAX(B2:B3) - 4000000000000", b3.subtract(base)},
                new Object[]{"ROUND(B2, 6) - 4000000000000", b2.subtract(base)},
                new Object[]{"ABS(-B2) - 4000000000000", b2.subtract(base)},
                new Object[]{"INT(B2)", base},
                new Object[]{"SUMIF(B2:B3, \">4000000000000\") - 8000000000000", b2.add(b3).subtract(base.multiply(BigDecimal.valueOf(2)))},
                new Object[]{"COUNTIF(B2:B3, \">4000000000000\")", BigDecimal.valueOf(2)},
                new Object[]{"AVERAGEIF(B2:B3, \">4000000000000\") - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"SUMIFS(B2:B3, B2:B3, \">4000000000000\") - 8000000000000", b2.add(b3).subtract(base.multiply(BigDecimal.valueOf(2)))},
                new Object[]{"COUNTIFS(B2:B3, \">4000000000000\")", BigDecimal.valueOf(2)},
                new Object[]{"AVERAGEIFS(B2:B3, B2:B3, \">4000000000000\") - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"MAXIFS(B2:B3, B2:B3, \">4000000000000\") - 4000000000000", b3.subtract(base)},
                new Object[]{"MINIFS(B2:B3, B2:B3, \">4000000000000\") - 4000000000000", b2.subtract(base)},
                new Object[]{"MEDIAN(B2:B2) - 4000000000000", b2.subtract(base)},
                new Object[]{"MEDIAN(B2:B3) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"PERCENTILE.INC(B2:B3, 0.5) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"QUARTILE.INC(B2:B3, 2) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"SMALL(B2:B3, 1) - 4000000000000", b2.subtract(base)},
                new Object[]{"LARGE(B2:B3, 1) - 4000000000000", b3.subtract(base)},
                new Object[]{"RANK.EQ(B2, B2:B3)", BigDecimal.valueOf(2)},
                new Object[]{"VAR.P(B2:B3)", new BigDecimal("0.000002").pow(2)},
                new Object[]{"STDEV.P(B2:B3)", new BigDecimal("0.000002")},
                new Object[]{"VAR.S(B2:B3)", new BigDecimal("0.000002").pow(2).multiply(BigDecimal.valueOf(2))},
                new Object[]{"STDEV.S(B2:B3)", new BigDecimal("0.000002").pow(2).multiply(BigDecimal.valueOf(2)).sqrt(mc)},
                new Object[]{"SUBTOTAL(1, B2:B3) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"SUBTOTAL(4, B2:B3) - 4000000000000", b3.subtract(base)},
                new Object[]{"SUBTOTAL(5, B2:B3) - 4000000000000", b2.subtract(base)},
                new Object[]{"SUBTOTAL(8, B2:B3)", new BigDecimal("0.000002")},
                new Object[]{"SUBTOTAL(9, B2:B2) - 4000000000000", b2.subtract(base)},
                new Object[]{"AGGREGATE(1, 0, B2:B3) - 4000000000000", b2.add(b3).divide(BigDecimal.valueOf(2)).subtract(base)},
                new Object[]{"AGGREGATE(4, 0, B2:B3) - 4000000000000", b3.subtract(base)},
                new Object[]{"AGGREGATE(5, 0, B2:B3) - 4000000000000", b2.subtract(base)},
                new Object[]{"AGGREGATE(9, 0, B2:B2) - 4000000000000", b2.subtract(base)},
                new Object[]{"IF(B2 > 4000000000000, B2 - 4000000000000, 0)", b2.subtract(base)},
                new Object[]{"INDEX(B2:B3, 1) - 4000000000000", b2.subtract(base)},
                new Object[]{"XLOOKUP(\"k1\", A2:A3, B2:B3) - 4000000000000", b2.subtract(base)},
                new Object[]{"VLOOKUP(\"k1\", A2:B3, 2, FALSE) - 4000000000000", b2.subtract(base)}
        );

        int row = 1;
        for (Object[] tc : cases) {
            String formula = (String) tc[0];
            BigDecimal expected = ((BigDecimal) tc[1]).stripTrailingZeros();
            String ref = "D" + row++;
            wb.setFormula("Audit", ref, formula);
            Object actual = wb.evaluate("Audit", ref);
            BigDecimal actualDec = actual instanceof BigDecimal bd
                    ? bd
                    : new BigDecimal(actual.toString());
            assertEquals(0, expected.compareTo(actualDec),
                    () -> "Formula " + formula + " expected " + expected + " but got " + actual);
        }
    }
}
