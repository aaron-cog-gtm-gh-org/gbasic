package org.gbasic.migration.examples.xlsx_cookbook;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxException;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Golden-file and source-derived branch tests for batch {@code wave-0-26-workbooks}
 * ({@code examples/xlsx_cookbook/01..07}).
 */
class XlsxCookbookBatchTest {

    @Test
    void x01_v01_openAndLookMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/01_open_and_look.bas",
                Example01OpenAndLook::main);
    }

    @Test
    void x01_v02_v03_missingWorkbookAndUnknownSheetRaise() {
        assertThrows(XlsxException.class, () -> XlsxCookbookWorkbook.open("examples/fixtures/xlsx/does_not_exist.xlsx"));

        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        XlsxException ex = assertThrows(XlsxException.class, () -> wb.dims("No Such Sheet"));
        assertEquals("xlsx: no such sheet: No Such Sheet", ex.getMessage());
    }

    @Test
    void x02_v01_cellsAreSparseMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/02_cells_are_sparse.bas",
                Example02CellsAreSparse::main);
    }

    @Test
    void x02_v02_v03_sparseLookupAndFormulaDistinction() {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        XlsxCookbookWorkbook.Cell a1 = wb.cell("Ledger", "A1");
        assertNotNull(a1);
        assertEquals("text", a1.kind());
        assertEquals("Account", a1.value());
        assertNull(a1.formula());

        assertNull(wb.cell("Ledger", "C2"));
        assertNull(wb.cell("Ledger", "A4"));

        XlsxCookbookWorkbook.Cell b5 = wb.cell("Ledger", "B5");
        assertNotNull(b5);
        assertEquals("SUM(B2:B3)", b5.formula());
    }

    @Test
    void x03_v01_formulaCellsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/03_formula_cells.bas",
                Example03FormulaCells::main);
    }

    @Test
    void x03_v02_evaluateComputesLiveWithoutMutatingCache() {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        wb.set("Ledger", "B2", Money.of("USD", "2000"));
        assertEquals(new BigDecimal("1900.75"), wb.evaluate("Ledger", "B5"));
        // Cached value remains stale until recalc
        assertEquals(new BigDecimal("1151.25"), wb.cell("Ledger", "B5").value());
    }

    @Test
    void x04_v01_editAndSaveMatchesGoldenAndCleansUp() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/04_edit_and_save.bas",
                Example04EditAndSave::main);
        assertFalse(Files.exists(XlsxCookbookWorkbook.resolvePath("examples/tmp_cookbook_edit.xlsx")));
    }

    @Test
    void x04_v02_v03_saveIsByteDeterministicAndPreservesVendorPart(@TempDir Path tempDir) throws IOException {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        byte[] origVendor = wb.part("xl/customData/vendor.xml");
        assertNotNull(origVendor);

        wb.set("Ledger", "B2", Money.of("USD", "9999.99"));
        wb.set("Ledger", "A1", "Renamed");
        wb.set("Ledger", "B6", false);

        Path first = tempDir.resolve("first.xlsx");
        Path second = tempDir.resolve("second.xlsx");
        int n1 = wb.save(first);
        int n2 = wb.save(second);
        assertEquals(n1, n2);
        assertArrayEquals(Files.readAllBytes(first), Files.readAllBytes(second));

        XlsxCookbookWorkbook reopened = XlsxCookbookWorkbook.open(first);
        assertArrayEquals(origVendor, reopened.part("xl/customData/vendor.xml"));
        assertEquals(new BigDecimal("9999.99"), reopened.cell("Ledger", "B2").value());
    }

    @Test
    void x05_v01_whatWritingRefusesMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/05_what_writing_refuses.bas",
                Example05WhatWritingRefuses::main);
    }

    @Test
    void x05_v02_v03_refusalsLeaveNoPartialEditsAndExactDurationSucceeds() {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");

        XlsxException formulaEx = assertThrows(XlsxException.class, () -> wb.set("Ledger", "B5", 1));
        assertEquals("xlsx.set: refusing to overwrite a formula cell; the formula would recalculate and revert the value",
                formulaEx.getMessage());
        assertEquals("SUM(B2:B3)", wb.cell("Ledger", "B5").formula());

        XlsxException yearEx = assertThrows(XlsxException.class,
                () -> wb.set("Ledger", "Z99", new GbDuration(1, 0, 0, 0, 0, 0, 0)));
        assertEquals("xlsx.set: a duration of months or years has no length in days, so no cell can hold it",
                yearEx.getMessage());
        assertNull(wb.cell("Ledger", "Z99"));

        assertTrue(wb.set("Ledger", "Z99", new GbDuration(0, 0, 0, 1, 12, 0, 0)));
        XlsxCookbookWorkbook.Cell z99 = wb.cell("Ledger", "Z99");
        assertNotNull(z99);
        assertEquals(new BigDecimal("1.5"), z99.value());
    }

    @Test
    void x06_v01_checkTheOracleMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/06_check_the_oracle.bas",
                Example06CheckTheOracle::main);
    }

    @Test
    void x06_v02_v03_checkDetectsDisagreementWhenCachedValueIsStale() {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        wb.set("Ledger", "B2", 2000);
        XlsxCookbookWorkbook.CheckResult r = wb.check("Ledger");
        assertEquals(1, r.agree()); // D7 = B5*2 still agrees with cached B5
        assertEquals(1, r.disagree()); // B5 = SUM(B2:B3) disagrees with cached 1151.25
        assertEquals(1, r.notes().size());
        assertEquals("disagree", r.notes().get(0).verdict());
        assertEquals("B5", r.notes().get(0).ref());
        assertEquals("", r.notes().get(0).blockedBy());
    }

    @Test
    void x07_v01_recalcAfterAnEditMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/xlsx_cookbook/07_recalc_after_an_edit.bas",
                Example07RecalcAfterAnEdit::main);
    }

    @Test
    void x07_v02_v03_v04_recalcIdempotenceCircularIsolationAndWholeWorkbook() {
        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        wb.set("Ledger", "B2", 1000);
        XlsxCookbookWorkbook.RecalcResult first = wb.recalc("Ledger");
        assertEquals(2, first.evaluated());
        assertEquals(2, first.changed());
        assertEquals(0, first.circular());

        XlsxCookbookWorkbook.RecalcResult second = wb.recalc("Ledger");
        assertEquals(2, second.evaluated());
        assertEquals(0, second.changed());
        assertEquals(0, second.circular());

        wb.set("Circular", "A2", 10);
        XlsxCookbookWorkbook.RecalcResult circ = wb.recalc("Circular");
        assertEquals(1, circ.evaluated());
        assertEquals(1, circ.changed());
        assertEquals(2, circ.circular());
        assertEquals(new BigDecimal("30"), wb.cell("Circular", "B2").value());

        XlsxCookbookWorkbook.RecalcResult all = wb.recalc();
        assertTrue(all.evaluated() >= 3);
        assertEquals(2, all.circular());
    }

    @Test
    void ledgerTotalsStayExactWhereDoubleAccumulationDrifts(@TempDir Path tempDir) {
        // Control: IEEE 754 double drifts on 0.1 + 0.2 and on 10 * 0.1
        double driftedPair = 0.1d + 0.2d;
        assertFalse(driftedPair == 0.3d);

        XlsxCookbookWorkbook wb = XlsxCookbookWorkbook.open("examples/fixtures/xlsx/basic.xlsx");
        wb.set("Ledger", "B2", Money.of("USD", "0.10"));
        wb.set("Ledger", "B3", Money.of("USD", "0.20"));

        XlsxCookbookWorkbook.RecalcResult r = wb.recalc("Ledger");
        assertEquals(2, r.evaluated());
        assertEquals(2, r.changed());
        assertEquals(new BigDecimal("0.3"), wb.cell("Ledger", "B5").value());
        assertEquals(new BigDecimal("0.6"), wb.cell("Ledger", "D7").value());

        // Round-trip through save + open preserves exact decimal text without binary drift
        Path saved = tempDir.resolve("exact_ledger.xlsx");
        wb.save(saved);
        XlsxCookbookWorkbook reopened = XlsxCookbookWorkbook.open(saved);
        assertEquals(new BigDecimal("0.1"), reopened.cell("Ledger", "B2").value());
        assertEquals(new BigDecimal("0.2"), reopened.cell("Ledger", "B3").value());
        assertEquals(new BigDecimal("0.3"), reopened.cell("Ledger", "B5").value());
        assertEquals(new BigDecimal("0.6"), reopened.cell("Ledger", "D7").value());
    }
}
