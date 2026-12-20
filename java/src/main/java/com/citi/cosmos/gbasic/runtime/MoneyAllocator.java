package com.citi.cosmos.gbasic.runtime;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Exact payable-unit allocation matching gBASIC {@code money.allocate} (src/eval.c:39980-40070).
 */
public final class MoneyAllocator {
    private static final long GUARD_FACTOR = 10_000L;

    private MoneyAllocator() {}

    public static List<GbMoney> allocate(GbMoney amount, int parts) {
        Objects.requireNonNull(amount, "amount");
        if (parts <= 0) {
            throw new GbMoneyException("money.allocate part count must be positive");
        }
        long[] weights = new long[parts];
        for (int i = 0; i < parts; i++) {
            weights[i] = 1L;
        }
        return allocate(amount, weights);
    }

    public static List<GbMoney> allocate(GbMoney amount, long[] weights) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(weights, "weights");
        if (weights.length == 0) {
            throw new GbMoneyException("money.allocate weights must not be empty");
        }
        long totalWeight = 0L;
        for (long w : weights) {
            if (w < 0) {
                throw new GbMoneyException("money.allocate weights must be whole numbers of 0 or more");
            }
            try {
                totalWeight = Math.addExact(totalWeight, w);
            } catch (ArithmeticException ex) {
                throw new GbMoneyException("money.allocate weights are too large");
            }
        }
        if (totalWeight <= 0) {
            throw new GbMoneyException("money.allocate weights must not all be zero");
        }

        long rawUnits = amount.scaledUnits();
        long minor = rawUnits / GUARD_FACTOR;
        long frac = rawUnits % GUARD_FACTOR;
        boolean negative = minor < 0 || (minor == 0 && frac < 0);
        BigInteger mag = BigInteger.valueOf(minor).abs();
        BigInteger totalWeightBig = BigInteger.valueOf(totalWeight);

        long[] shares = new long[weights.length];
        BigInteger assigned = BigInteger.ZERO;
        for (int i = 0; i < weights.length; i++) {
            BigInteger share = mag.multiply(BigInteger.valueOf(weights[i])).divide(totalWeightBig);
            shares[i] = share.longValueExact();
            assigned = assigned.add(share);
        }
        long remainder = mag.subtract(assigned).longValueExact();

        for (int i = 0; i < weights.length && remainder > 0; i++) {
            if (weights[i] == 0) {
                continue;
            }
            shares[i] += 1L;
            remainder--;
        }

        List<GbMoney> result = new ArrayList<>(weights.length);
        for (int i = 0; i < weights.length; i++) {
            long units;
            try {
                units = Math.multiplyExact(shares[i], GUARD_FACTOR);
            } catch (ArithmeticException ex) {
                throw new GbMoneyException("money value is out of range");
            }
            if (negative) {
                units = -units;
            }
            if (i == 0) {
                units = Math.addExact(units, frac);
            }
            result.add(GbMoney.fromScaledUnits(amount.currency(), units));
        }
        return result;
    }
}
