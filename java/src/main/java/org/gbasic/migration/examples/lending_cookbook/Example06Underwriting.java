package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.usd;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.stdlib.Lending;

/** Converted from examples/lending_cookbook/06_underwriting.bas. */
public final class Example06Underwriting {
    private Example06Underwriting() {}

    public static void main(String[] args) {
        var loanAmount = usd("240000.00");
        var value = usd("300000.00");
        var monthlyDebt = usd("2000.00");
        var monthlyIncome = usd("6000.00");
        var monthlyPayment = usd("1498.88");
        var noi = usd("130000.00");
        var debtService = usd("100000.00");
        GbPrint.print("loan to value:       " + pct(Lending.ltv(loanAmount, value)));
        GbPrint.print("debt to income:      " + pct(Lending.dti(monthlyDebt, monthlyIncome)));
        GbPrint.print("payment to income:   " + pct(Lending.paymentToIncome(monthlyPayment, monthlyIncome)));

        var dscr = (GbNumber) Lending.dscr(noi, debtService);
        GbPrint.print("");
        GbPrint.print("debt service coverage: " + dscr.round(4));
        GbPrint.print("  above 1 is healthy — the inverse of the three above.");
        GbPrint.print("  healthy here?        " + (dscr.compare(GbNumber.integer(1)) == GbNumber.Order.GREATER));

        Object noIncome = Lending.dti(monthlyDebt, Missing.NOTHING);
        GbPrint.print("");
        GbPrint.print("with no income on file:");
        GbPrint.print("  is it unknown?  " + (noIncome == Missing.UNKNOWN));
        GbPrint.print("  is it zero?     " + GbPrint.format(equalsZero(noIncome)));
        GbPrint.print("with an income of exactly zero:");
        GbPrint.print("  is it unknown?  " + (Lending.dti(monthlyDebt, usd("0.00")) == Missing.UNKNOWN));
    }

    static String pct(Object ratio) {
        if (ratio == Missing.UNKNOWN) {
            return "unknown";
        }
        var scaled = ((GbNumber) ratio).calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), warning -> {});
        return scaled.round(2) + "%";
    }

    private static Object equalsZero(Object ratio) {
        return ratio == Missing.UNKNOWN ? Missing.UNKNOWN
                : ((GbNumber) ratio).compare(GbNumber.integer(0)) == GbNumber.Order.EQUAL;
    }
}
