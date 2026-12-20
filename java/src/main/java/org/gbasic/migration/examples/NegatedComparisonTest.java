package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class NegatedComparisonTest {
    private NegatedComparisonTest() {}

    enum Operator { NOT_GREATER_OR_EQUAL, NOT_LESS_OR_EQUAL }

    public static void main(String[] args) {
        Operator notGe = Operator.NOT_GREATER_OR_EQUAL;
        if (compare(3, notGe, 4)) GbPrint.print("3 !>= 4 true");
        if (compare(4, notGe, 4)) GbPrint.print("4 !>= 4 true");
        if (compare(5, notGe, 4)) GbPrint.print("5 !>= 4 true");

        Operator notLe = Operator.NOT_LESS_OR_EQUAL;
        if (compare(3, notLe, 4)) GbPrint.print("3 !<= 4 true");
        if (compare(4, notLe, 4)) GbPrint.print("4 !<= 4 true");
        if (compare(5, notLe, 4)) GbPrint.print("5 !<= 4 true");

        long n = 3;
        long m = 5;
        if (passThrough(n, notGe, 4)) GbPrint.print("modifier !>= true");
        if (passThrough(m, notLe, 4)) GbPrint.print("modifier !<= true");
    }

    static boolean passThrough(long left, Operator operator, long right) {
        return compare(left, operator, right);
    }

    static boolean compare(long left, Operator operator, long right) {
        return switch (operator) {
            case NOT_GREATER_OR_EQUAL -> left < right;
            case NOT_LESS_OR_EQUAL -> left > right;
        };
    }
}
