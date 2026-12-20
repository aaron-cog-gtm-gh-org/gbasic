package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbBitwise.*;

public final class BitwiseTest {
    private BitwiseTest() {}

    public static void main(String[] args) {
        GbPrint.print("and " + BAND.apply(12, 10));
        GbPrint.print("or " + BOR.apply(12, 10));
        GbPrint.print("xor " + BXOR.apply(12, 10));
        GbPrint.print("shl " + SHL.apply(1, 8));
        GbPrint.print("shr " + SHR.apply(256, 4));
        GbPrint.print("rot0 " + ROTL.apply(123, 0));
        GbPrint.print("not0 " + (BNOT.apply(0) == 4294967295L));
        GbPrint.print("not_ff " + (BNOT.apply(255) == 4294967040L));
        GbPrint.print("involution " + (BNOT.apply(BNOT.apply(305419896)) == 305419896));
        GbPrint.print("shl_wrap " + (SHL.apply(2147483648L, 1) == 0));
        GbPrint.print("rotl_msb " + (ROTL.apply(2147483648L, 1) == 1));
        GbPrint.print("rotr_lsb " + (ROTR.apply(1, 1) == 2147483648L));
        GbPrint.print("mask_ident " + (BAND.apply(BNOT.apply(0), 305419896) == 305419896));

        int r = 18;
        int g = 52;
        int b = 86;
        int a = 120;
        long rgba = BOR.apply(BOR.apply(BOR.apply(SHL.apply(r, 24), SHL.apply(g, 16)), SHL.apply(b, 8)), a);
        GbPrint.print("pack " + (rgba == 305419896));
        GbPrint.print("unpack " + BAND.apply(SHR.apply(rgba, 24), 255) + " " + BAND.apply(SHR.apply(rgba, 16), 255)
                + " " + BAND.apply(SHR.apply(rgba, 8), 255) + " " + BAND.apply(rgba, 255));

        GbPrint.print("edge_max " + (BAND.apply(4294967295L, 4294967295L) == 4294967295L));
        GbPrint.print("shr31 " + SHR.apply(2147483648L, 31));
    }
}
