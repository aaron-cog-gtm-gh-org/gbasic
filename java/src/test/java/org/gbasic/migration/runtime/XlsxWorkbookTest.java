package org.gbasic.migration.runtime;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XlsxWorkbookTest {

    @Test
    void formulaEngineCoversOperatorsAndBuiltins() {
        XlsxFormulaEngine.EvalOutcome add = XlsxFormulaEngine.evaluate("=1+2*3", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertFalse(add.unsupported());
        assertEquals(new BigDecimal("7"), add.value().num());

        XlsxFormulaEngine.EvalOutcome cmp = XlsxFormulaEngine.evaluate("10<>5", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, cmp.value().bool());

        XlsxFormulaEngine.EvalOutcome logic = XlsxFormulaEngine.evaluate(
                "AND(OR(FALSE, TRUE), NOT(FALSE))", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(true, logic.value().bool());

        XlsxFormulaEngine.EvalOutcome math = XlsxFormulaEngine.evaluate(
                "ABS(-4.2) + INT(3.9) + LEN(\"hello\")", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY);
        assertEquals(new BigDecimal("12.2"), math.value().num());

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
        assertEquals(new BigDecimal("12"), extra.value().num());

        assertEquals(true, XlsxFormulaEngine.evaluate("1<=1", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("2>=2", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("1<2", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(true, XlsxFormulaEngine.evaluate("\"a\"=\"A\"", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().bool());
        assertEquals(new BigDecimal("10"), XlsxFormulaEngine.evaluate("SUM(Sheet2!A1:A2)", "S",
                (sh, r) -> "Sheet2".equals(sh) ? XlsxFormulaEngine.Val.num(5) : XlsxFormulaEngine.Val.EMPTY).value().num());
        assertEquals("second", XlsxFormulaEngine.evaluate("'Notes & Refs'!A1", "S",
                (sh, r) -> "Notes & Refs".equals(sh) ? XlsxFormulaEngine.Val.str("second") : XlsxFormulaEngine.Val.EMPTY).value().str());
        assertEquals("#DIV/0!", XlsxFormulaEngine.evaluate("#DIV/0! + 1", "S", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().str());

        assertFalse(XlsxFormulaEngine.extractDependencies("'Notes & Refs'!A1:A2 + Sheet2!B1", "S").isEmpty());
    }

    @Test
    void formulaSumAvoidsDoubleAccumulationDrift() {
        double doubleSum = 0.0;
        for (int i = 0; i < 10; i++) {
            doubleSum += 0.1d;
        }
        assertNotEquals(1.0d, doubleSum);

        XlsxFormulaEngine.EvalOutcome tenDimes = XlsxFormulaEngine.evaluate(
                "SUM(A1:A10)", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.num(new BigDecimal("0.10")));
        assertEquals(BigDecimal.ONE, tenDimes.value().num());

        XlsxFormulaEngine.EvalOutcome hundredCents = XlsxFormulaEngine.evaluate(
                "SUM(A1:A100)", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.num(new BigDecimal("0.01")));
        assertEquals(BigDecimal.ONE, hundredCents.value().num());
    }

    @Test
    void exponentiationIsExactForIntegerExponentsAndRefusesDoubleFallbackOnMoneyCells() {
        BigDecimal balance = new BigDecimal("4000000000000.000004");
        XlsxFormulaEngine.Val moneyCell = XlsxFormulaEngine.Val.num(balance, true);

        XlsxFormulaEngine.EvalOutcome reciprocalViaPow = XlsxFormulaEngine.evaluate(
                "B2^-1", "Ledger", (sh, r) -> "B2".equals(r) ? moneyCell : XlsxFormulaEngine.Val.EMPTY);
        XlsxFormulaEngine.EvalOutcome reciprocalViaDiv = XlsxFormulaEngine.evaluate(
                "1/B2", "Ledger", (sh, r) -> "B2".equals(r) ? moneyCell : XlsxFormulaEngine.Val.EMPTY);

        BigDecimal expected = new BigDecimal("2.4999999999999999975E-13");
        assertEquals(expected, reciprocalViaDiv.value().num());
        assertEquals(expected, reciprocalViaPow.value().num());
        // Control: double pow collapses the low-order digits to 2.5E-13
        assertNotEquals(expected, BigDecimal.valueOf(Math.pow(balance.doubleValue(), -1.0)));

        // Positive and negative integer exponents stay exact in BigDecimal
        assertEquals(new BigDecimal("10010.0025"),
                XlsxFormulaEngine.evaluate("100.05^2", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().num());
        assertEquals(new BigDecimal("0.25"),
                XlsxFormulaEngine.evaluate("2^-2", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().num());
        assertEquals(BigDecimal.ONE,
                XlsxFormulaEngine.evaluate("B2^0", "Ledger", (sh, r) -> moneyCell).value().num());
        assertEquals("#DIV/0!",
                XlsxFormulaEngine.evaluate("0^-1", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().str());

        // Non-integer exponents: refused on money-backed cells and derived expressions,
        // double fallback allowed on non-money values
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("B2^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(B2+0)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("SUM(B2:B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(B2*1)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(B2/1)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(-B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(B2%)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("AVERAGE(B2:B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("MIN(B2:B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("MAX(B2:B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("ROUND(B2,2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("ABS(B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("INT(B2)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());
        assertEquals("#VALUE!",
                XlsxFormulaEngine.evaluate("(B2^1)^0.5", "Ledger", (sh, r) -> moneyCell).value().str());

        assertEquals(new BigDecimal("2"),
                XlsxFormulaEngine.evaluate("4^0.5", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().num());
        assertEquals(new BigDecimal("2"),
                XlsxFormulaEngine.evaluate("(4+0)^0.5", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().num());
        assertEquals(new BigDecimal("2"),
                XlsxFormulaEngine.evaluate("SUM(4)^0.5", "Ledger", (sh, r) -> XlsxFormulaEngine.Val.EMPTY).value().num());

        // End-to-end through XlsxWorkbook with currency-formatted Ledger!B2
        XlsxWorkbook wb = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        wb.set("Ledger", "B2", Money.of("USD", "4000000000000.000004"));
        assertEquals(balance, wb.cell("Ledger", "B2").value());
        assertEquals(expected, wb.evaluateFormula("Ledger", "B2^-1").value().num());
        assertEquals("#VALUE!", wb.evaluateFormula("Ledger", "B2^0.5").value().str());
    }

    @Test
    void moneyProvenanceAndAllOperatorsFunctionsMatchBigDecimalControlAcrossAllCellFormats() {
        Money sampleMoney = Money.of("USD", "4000000000000.000004");
        BigDecimal sampleDecimal = new BigDecimal("4000000000000.000004");

        // Cell formats in basic.xlsx: currency ("$"#,##0.00), General (new cell), General (overwritten text), date (yyyy-mm-dd)
        record CellTarget(String sheet, String ref, String label) {}
        List<CellTarget> targets = List.of(
                new CellTarget("Ledger", "B2", "currency"),
                new CellTarget("Ledger", "C2", "general-new"),
                new CellTarget("Ledger", "A1", "general-existing"),
                new CellTarget("Ledger", "A6", "date-overwritten")
        );

        record Case(String exprTemplate, boolean expectMoneyRefusal) {}
        List<Case> cases = List.of(
                // Arithmetic operators
                new Case("{R}+0", false),
                new Case("{R}+0.10", false),
                new Case("{R}-0.000004", false),
                new Case("{R}*2", false),
                new Case("{R}/2", false),
                new Case("1/{R}", false),
                new Case("+{R}", false),
                new Case("-{R}", false),
                new Case("{R}%", false),
                // Exponentiation (exact integer powers vs non-integer refusal)
                new Case("{R}^0", false),
                new Case("{R}^1", false),
                new Case("{R}^2", false),
                new Case("{R}^-1", false),
                new Case("{R}^-2", false),
                new Case("{R}^0.5", true),
                // Comparisons & concatenation
                new Case("{R}=4000000000000.000004", false),
                new Case("{R}<>0", false),
                new Case("{R}>4000000000000", false),
                new Case("{R}>=4000000000000.000004", false),
                new Case("{R}<5000000000000", false),
                new Case("{R}<=4000000000000.000004", false),
                new Case("{R}&\"\"", false),
                // Built-in functions
                new Case("SUM({R}:{R})", false),
                new Case("AVERAGE({R}:{R})", false),
                new Case("MIN({R}:{R})", false),
                new Case("MAX({R}:{R})", false),
                new Case("COUNT({R}:{R})", false),
                new Case("COUNTA({R}:{R})", false),
                new Case("IF(TRUE,{R},0)", false),
                new Case("IFERROR({R},0)", false),
                new Case("ROUND({R},2)", false),
                new Case("ABS(-{R})", false),
                new Case("INT({R})", false),
                new Case("AND({R}>0,TRUE)", false),
                new Case("OR(FALSE,{R}>0)", false),
                new Case("NOT({R}=0)", false),
                new Case("LEN({R})", false),
                new Case("ISERROR({R})", false),
                new Case("ISBLANK({R})", false),
                // Derived expressions must preserve money provenance through non-integer exponentiation
                new Case("({R}+0)^0.5", true),
                new Case("({R}-0)^0.5", true),
                new Case("({R}*1)^0.5", true),
                new Case("({R}/1)^0.5", true),
                new Case("(-(-{R}))^0.5", true),
                new Case("({R}%)^0.5", true),
                new Case("({R}^1)^0.5", true),
                new Case("SUM({R}:{R})^0.5", true),
                new Case("AVERAGE({R}:{R})^0.5", true),
                new Case("MIN({R}:{R})^0.5", true),
                new Case("MAX({R}:{R})^0.5", true),
                new Case("ROUND({R},2)^0.5", true),
                new Case("ABS({R})^0.5", true),
                new Case("INT({R})^0.5", true),
                new Case("IF(TRUE,{R},0)^0.5", true),
                new Case("IFERROR({R},0)^0.5", true)
        );

        for (CellTarget target : targets) {
            XlsxWorkbook wbMoney = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
            XlsxWorkbook wbControl = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
            wbMoney.set(target.sheet(), target.ref(), sampleMoney);
            wbControl.set(target.sheet(), target.ref(), sampleDecimal);

            for (Case tc : cases) {
                String formula = tc.exprTemplate().replace("{R}", target.ref());
                XlsxFormulaEngine.EvalOutcome moneyOut = wbMoney.evaluateFormula(target.sheet(), formula);
                XlsxFormulaEngine.EvalOutcome controlOut = wbControl.evaluateFormula(target.sheet(), formula);
                String desc = target.label() + " (" + target.sheet() + "!" + target.ref() + "): " + formula;

                assertFalse(moneyOut.unsupported(), desc);
                assertFalse(controlOut.unsupported(), desc);
                if (tc.expectMoneyRefusal()) {
                    assertEquals(XlsxFormulaEngine.Kind.ERROR, moneyOut.value().kind(), desc);
                    assertEquals("#VALUE!", moneyOut.value().str(), desc);
                    assertEquals(XlsxFormulaEngine.Kind.NUMBER, controlOut.value().kind(), desc);
                } else {
                    assertEquals(controlOut.value().kind(), moneyOut.value().kind(), desc);
                    assertEquals(controlOut.value().toJavaValue(), moneyOut.value().toJavaValue(), desc);
                }
            }
        }
    }

    @Test
    void setSupportsMoneyBigDecimalDateTimeGbNumberAndValidatesRefAndType() {
        XlsxWorkbook wb = XlsxWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        assertTrue(wb.set("Ledger", "C2", GbNumber.parse("42.5")));
        assertEquals(new BigDecimal("42.5"), wb.cell("Ledger", "C2").value());

        assertTrue(wb.set("Ledger", "C6", Money.of("USD", "9999.99")));
        assertEquals(new BigDecimal("9999.99"), wb.cell("Ledger", "C6").value());

        assertTrue(wb.set("Ledger", "C7", new BigDecimal("12345678901234567.89")));
        assertEquals(new BigDecimal("12345678901234567.89"), wb.cell("Ledger", "C7").value());

        assertTrue(wb.set("Ledger", "C3", GbDateTime.date(LocalDate.of(2023, 3, 15), GbDateTime.Precision.DAY)));
        assertEquals(new BigDecimal("45000"), wb.cell("Ledger", "C3").value());

        assertTrue(wb.set("Ledger", "C4", GbDateTime.time(LocalTime.of(12, 0, 0), GbDateTime.Precision.SECOND)));
        assertEquals(new BigDecimal("0.5"), wb.cell("Ledger", "C4").value());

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
