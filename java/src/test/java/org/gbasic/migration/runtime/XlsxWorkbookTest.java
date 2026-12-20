package org.gbasic.migration.runtime;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XlsxWorkbookTest {

    @Test
    void formulaEngineCoversOperatorsAndBuiltins() {
        XlsxFormulaEngine.EvalOutcome add = XlsxFormulaEngine.evaluate("=1+2*3", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertFalse(add.unsupported());
        assertEquals(7.0, add.value().num(), 1e-9);

        XlsxFormulaEngine.EvalOutcome cmp = XlsxFormulaEngine.evaluate("10<>5", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, cmp.value().bool());

        XlsxFormulaEngine.EvalOutcome logic = XlsxFormulaEngine.evaluate(
                "AND(OR(FALSE, TRUE), NOT(FALSE))", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, logic.value().bool());

        XlsxFormulaEngine.EvalOutcome math = XlsxFormulaEngine.evaluate(
                "ABS(-4.2) + INT(3.9) + LEN(\"hello\")", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(12.2, math.value().num(), 1e-9);

        XlsxFormulaEngine.EvalOutcome err = XlsxFormulaEngine.evaluate(
                "ISERROR(1/0)", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, err.value().bool());

        XlsxFormulaEngine.EvalOutcome blank = XlsxFormulaEngine.evaluate(
                "ISBLANK(Z99)", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, blank.value().bool());

        XlsxFormulaEngine.EvalOutcome unsup = XlsxFormulaEngine.evaluate(
                "_xll.CUSTOM_FN(1)", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertTrue(unsup.unsupported());
        assertEquals("_XLL.CUSTOM_FN", unsup.blockedBy());

        assertTrue(XlsxFormulaEngine.isVolatileFormula("NOW()"));
        assertTrue(XlsxFormulaEngine.isVolatileFormula("TODAY()+1"));
        assertTrue(XlsxFormulaEngine.isVolatileFormula("RAND()"));
        assertFalse(XlsxFormulaEngine.isVolatileFormula("\"NOW()\""));

        XlsxFormulaEngine.EvalOutcome extra = XlsxFormulaEngine.evaluate(
                "COUNTA(A1:A2, \"a\"\"b\") + (+1e1) - 1", "S",
                (sh, r) -> "A1".equals(r) ? XlsxFormulaEngine.Val.num(5) : XlsxFormulaEngine.Val.str("hi"));
        assertEquals(12.0, extra.value().num(), 1e-9);

        assertEquals(true, XlsxFormulaEngine.evaluate("1<=1", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("2>=2", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("1<2", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("\"a\"=\"A\"", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(10.0, XlsxFormulaEngine.evaluate("SUM(Sheet2!A1:A2)", "S",
                (sh, r) -> "Sheet2".equals(sh) ? XlsxFormulaEngine.Val.num(5) : XlsxFormulaEngine.Val.EMPTY).value().num(), 1e-9);
        assertEquals("second", XlsxFormulaEngine.evaluate("'Notes & Refs'!A1", "S",
                (sh, r) -> "Notes & Refs".equals(sh) ? XlsxFormulaEngine.Val.str("second") : XlsxFormulaEngine.Val.EMPTY).value().str());
        assertEquals("#DIV/0!", XlsxFormulaEngine.evaluate("#DIV/0! + 1", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().str());

        assertFalse(XlsxFormulaEngine.extractDependencies("'Notes & Refs'!A1:A2 + Sheet2!B1", "S").isEmpty());
    }

    @Test
    void setSupportsDateTimeGbNumberAndValidatesRefAndType() {
        XlsxWorkbook wb = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        assertTrue(wb.set("Ledger", "C2", GbNumber.parse("42.5")));
        assertEquals(42.5, ((Number) wb.cell("Ledger", "C2").value()).doubleValue(), 1e-9);

        assertTrue(wb.set("Ledger", "C3", GbDateTime.date(LocalDate.of(2023, 3, 15), GbDateTime.Precision.DAY)));
        assertEquals(45000.0, ((Number) wb.cell("Ledger", "C3").value()).doubleValue(), 1e-9);

        assertTrue(wb.set("Ledger", "C4", GbDateTime.time(LocalTime.of(12, 0, 0), GbDateTime.Precision.SECOND)));
        assertEquals(0.5, ((Number) wb.cell("Ledger", "C4").value()).doubleValue(), 1e-9);

        assertThrows(XlsxException.class,
                () -> wb.set("Ledger", "C5", GbDateTime.date(LocalDate.of(1899, 1, 1), GbDateTime.Precision.DAY)));
        assertThrows(XlsxException.class, () -> wb.set("Ledger", "NOTAREF", 1));
        assertThrows(XlsxException.class, () -> wb.set("Ledger", "C5", new Object()));
    }

    @Test
    void macroSheetAndDate1904FixturesWork() {
        XlsxWorkbook macro = XlsxWorkbook.open("examples/fixtures/xlsx/macro_sheet.xlsx");
        assertNotNull(macro.sheets());
        for (String name : macro.sheets()) {
            assertNotNull(macro.cells(name));
            assertNotNull(macro.dims(name));
        }

        XlsxWorkbook d1904 = XlsxWorkbook.open("examples/fixtures/xlsx/formats1904.xlsx");
        assertFalse(d1904.sheets().isEmpty());
        assertNotNull(d1904.cells(d1904.sheets().get(0)));
        assertNull(d1904.part("xl/doesNotExist.xml"));
    }
}
