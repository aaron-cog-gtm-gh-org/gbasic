package org.gbasic.migration.examples;

import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbBitwise.BAND;
import static org.gbasic.migration.runtime.GbBitwise.BOR;
import static org.gbasic.migration.runtime.GbBitwise.SHL;

public final class HexLiteralTest {
    private HexLiteralTest() {}

    public static void main(String[] args) {
        GbPrint.print(0xFF);
        GbPrint.print(0x10);
        GbPrint.print(0x00);
        GbPrint.print(0xDEADBEEFL);
        GbPrint.print(0Xabcdef);
        GbPrint.print(0xff);

        GbPrint.print(0xFF00 + 0x00FF);
        GbPrint.print(BAND.apply(0xFF00, 0x0FF0));
        GbPrint.print(BOR.apply(0xF0, 0x0F));
        GbPrint.print(SHL.apply(0x1, 4));

        GbPrint.print(1000000);
        GbPrint.print(4294967295L);
        GbPrint.print(305419896);
        GbPrint.print(0 - 2000000000);

        GbPrint.print(GbNumber.parse("3.14159"));
        GbPrint.print(GbNumber.parse("1.5"));
        GbPrint.print(GbNumber.parse("0.001"));
        GbPrint.print(List.of(1000000000, 2000000000, 255));
    }
}
