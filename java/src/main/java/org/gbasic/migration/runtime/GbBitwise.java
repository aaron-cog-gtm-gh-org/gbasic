package org.gbasic.migration.runtime;

import java.util.Locale;

/** The gBASIC bitwise builtins return exact unsigned 32-bit values. */
public enum GbBitwise {
    BAND, BOR, BXOR, BNOT, SHL, SHR, ROTL, ROTR;

    public long apply(double... args) {
        String name = name().toLowerCase(Locale.ROOT);
        int count = this == BNOT ? 1 : 2;
        if (args.length != count) {
            throw new IllegalArgumentException(name + " expects " + count + (count == 1 ? " argument" : " arguments"));
        }
        double left = args[0];
        int x;
        int y = 0;
        switch (this) {
            case BAND, BOR, BXOR -> {
                if (!isUnsignedWord(left) || !isUnsignedWord(args[1])) {
                    throw new IllegalArgumentException(name + ": operands must be integers in [0, 2^32)");
                }
                x = (int) (long) left;
                y = (int) (long) args[1];
            }
            case BNOT -> {
                if (!isUnsignedWord(left)) {
                    throw new IllegalArgumentException(name + ": operand must be an integer in [0, 2^32)");
                }
                x = (int) (long) left;
            }
            default -> {
                if (!isUnsignedWord(left)) {
                    throw new IllegalArgumentException(name + ": value must be an integer in [0, 2^32)");
                }
                double shift = args[1];
                if (!(shift >= 0 && shift <= 31 && shift == Math.floor(shift))) {
                    throw new IllegalArgumentException(name + ": shift/rotate count must be an integer in [0, 31]");
                }
                x = (int) (long) left;
                y = (int) shift;
            }
        }
        return Integer.toUnsignedLong(switch (this) {
            case BAND -> x & y;
            case BOR -> x | y;
            case BXOR -> x ^ y;
            case BNOT -> ~x;
            case SHL -> x << y;
            case SHR -> x >>> y;
            case ROTL -> Integer.rotateLeft(x, y);
            case ROTR -> Integer.rotateRight(x, y);
        });
    }

    private static boolean isUnsignedWord(double value) {
        return value >= 0 && value < 0x1.0p32 && value == Math.floor(value);
    }
}
