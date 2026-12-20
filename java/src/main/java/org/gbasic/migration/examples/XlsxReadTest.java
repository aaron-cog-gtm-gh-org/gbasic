package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;

public final class XlsxReadTest {
    private XlsxReadTest() {}

    public static void main(String[] args) {
        GbXlsx wb = GbXlsx.open("examples/fixtures/xlsx/basic.xlsx");
        GbPrint.print("handle kind = " + wb.typeName());
        GbPrint.print("sheets      = " + String.join(" | ", wb.sheets()));

        GbPrint.print("");
        GbPrint.print("== the part tree: everything retained ==");
        for (GbXlsx.PartInfo p : wb.parts()) {
            GbPrint.print("  " + p.name() + "  bytes=" + p.bytes() + "  modelled=" + p.modelled());
        }

        GbPrint.print("");
        GbPrint.print("== a part nothing models survives byte-for-byte ==");
        GbPrint.print(wb.part("xl/customData/vendor.xml"));
        GbPrint.print("absent part = " + (wb.part("xl/nope.xml") == null));

        GbPrint.print("");
        GbPrint.print("== cells are SPARSE: absent, not blank ==");
        GbXlsx.Dims d = wb.dims("Ledger");
        GbPrint.print("used rows " + d.firstRow() + "-" + d.lastRow() + ", cols " + d.firstCol() + "-" + d.lastCol());
        GbPrint.print("cell count  = " + wb.cells("Ledger").size());
        for (GbXlsx.CellInfo c : wb.cells("Ledger")) {
            String f = c.formula() != null ? c.formula() : "-";
            GbPrint.print("  " + c.ref() + "  kind=" + c.kind() + "  style=" + c.style()
                    + "  formula=" + f + "  value=" + GbPrint.format(c.value()));
        }

        GbPrint.print("");
        GbPrint.print("== a formula cell keeps BOTH halves ==");
        GbXlsx.CellInfo b5 = wb.cell("Ledger", "B5");
        GbPrint.print("formula = " + b5.formula());
        GbPrint.print("cached  = " + GbPrint.format(b5.value()));

        GbPrint.print("");
        GbPrint.print("== the second sheet, resolved through r:id not by guessing ==");
        for (GbXlsx.CellInfo c : wb.cells("Notes & Refs")) {
            GbPrint.print("  " + c.ref() + " = " + GbPrint.format(c.value()));
        }

        GbPrint.print("");
        GbPrint.print("== handles are reference semantics ==");
        GbXlsx other = wb;
        GbPrint.print("same handle = " + (other == wb));
    }
}
