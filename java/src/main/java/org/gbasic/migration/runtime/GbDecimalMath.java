package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class GbDecimalMath {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal EPS = new BigDecimal("1e-36");
    private static final BigDecimal LN2 = new BigDecimal("0.6931471805599453094172321214581766");

    private GbDecimalMath() {}

    public static BigDecimal exp(BigDecimal x) {
        int power = x.divide(LN2, MC).setScale(0, RoundingMode.DOWN).intValueExact();
        BigDecimal remainder = x.subtract(LN2.multiply(BigDecimal.valueOf(power), MC));
        BigDecimal sum = BigDecimal.ONE, term = BigDecimal.ONE;
        for (int i = 1; term.abs().compareTo(EPS) > 0; i++) {
            term = term.multiply(remainder, MC).divide(BigDecimal.valueOf(i), MC);
            sum = sum.add(term, MC);
        }
        return sum.multiply(TWO.pow(power, MC), MC);
    }
}
