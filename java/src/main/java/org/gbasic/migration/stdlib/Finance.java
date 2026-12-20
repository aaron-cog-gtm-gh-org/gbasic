package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDecimalMath;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbOps.Site;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.ZERO;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;

public final class Finance {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal LAST = BigDecimal.TEN;
    private static final BigDecimal FIRST = new BigDecimal("-0.999999");
    private static final BigDecimal EPS = new BigDecimal("1e-36");
    private static final BigDecimal LN2 = new BigDecimal("0.6931471805599453094172321214581766");
    private static final Set<Integer> EXACTNESS_WARNING_SITES = ConcurrentHashMap.newKeySet();
    private static final GbNumber INT_ONE = GbNumber.integer(1);

    private Finance() {}

    private static GbError error(int line, int column, String message) {
        return new GbError(message, 2000, "stdlib/finance.bas", line, column);
    }

    private static GbError arithmetic(int code, int line, int column, String message) {
        return new GbError(message, code, "stdlib/finance.bas", line, column);
    }

    public record Installment(long period, Money payment, Money interest, Money principal, Money balance) {}

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal number) return number;
        if (value instanceof GbNumber number) {
            return number.kind() == GbNumber.Kind.INEXACT
                    ? Double.isFinite(number.doubleValue()) ? new BigDecimal(number.toString()) : null
                    : number.exactValue();
        }
        if (value instanceof Integer number) return BigDecimal.valueOf(number);
        if (value instanceof Long number) return BigDecimal.valueOf(number);
        return null;
    }

    private static BigDecimal checkedRate(Object value, String who) {
        if (value instanceof GbNumber n && n.kind() == GbNumber.Kind.INEXACT
                && !Double.isFinite(n.doubleValue())) {
            if (n.doubleValue() <= -1) throw error(38, 13, who + " needs a period rate above -100%");
            return null;
        }
        BigDecimal rate = decimal(value);
        if (rate == null) throw error(35, 13, who + " expects the period rate as a number (0.05 is 5%)");
        if (rate.compareTo(ONE.negate()) <= 0) throw error(38, 13, who + " needs a period rate above -100%");
        return rate;
    }

    private record Periods(BigDecimal exact) {
        double binary() { return exact == null ? Double.POSITIVE_INFINITY : exact.doubleValue(); }
        boolean past(long period) { return exact != null && exact.compareTo(BigDecimal.valueOf(period)) < 0; }
        boolean endsAt(long period) { return exact != null && exact.compareTo(BigDecimal.valueOf(period)) == 0; }
        boolean exceeds(Periods other) {
            return other.exact != null && (exact == null || exact.compareTo(other.exact) > 0);
        }
    }

    private static Periods periods(Object value, String who) {
        BigDecimal n = decimal(value);
        if (n != null && n.signum() > 0 && n.stripTrailingZeros().scale() <= 0) return new Periods(n);
        if (positiveInfinity(value)) return new Periods(null);
        throw error(45, 13, who + " expects a whole number of periods, 1 or more");
    }

    private static boolean positiveInfinity(Object value) {
        return value instanceof GbNumber n && n.kind() == GbNumber.Kind.INEXACT
                && n.doubleValue() == Double.POSITIVE_INFINITY;
    }

    private static BigDecimal flag(Object timing, String who) {
        if ("end".equals(timing)) return ZERO;
        if ("begin".equals(timing)) return ONE;
        throw error(78, 13, who + " expects timing of \"end\" or \"begin\"");
    }

    private record Pair(Money first, Money second) {}

    private static Pair pair(Object first, Object second, String who) {
        if (first instanceof Money a && second instanceof Money b) return new Pair(a, b);
        if (first instanceof Money a && isZero(second)) return new Pair(a, zero(a));
        if (second instanceof Money b && isZero(first)) return new Pair(zero(b), b);
        if (!(first instanceof Money) && !(second instanceof Money)) throw error(236, 13, who + " needs at least one amount as money");
        throw error(238, 9, who + " expects money, or 0, for each amount");
    }

    private static boolean isZero(Object value) {
        BigDecimal number = decimal(value);
        return number != null && number.signum() == 0;
    }

    private static Money zero(Money currency) {
        return new Money(currency.currency(), 0);
    }

    private static Money quantize(Money model, BigDecimal value, int line, int column) {
        int scale = model.amount().scale();
        try {
            return new Money(model.currency(), value.setScale(scale, RoundingMode.HALF_EVEN).unscaledValue().longValueExact());
        } catch (ArithmeticException failure) {
            throw new GbError("money value is out of range", 1003, "stdlib/finance.bas", line, column);
        }
    }

    private static Money mul(Money money, BigDecimal scalar, int line, int column) {
        return mul(money, scalar.doubleValue(), () -> scalar, line, column);
    }

    private static Money mul(Money money, double binary, Supplier<BigDecimal> exact, int line, int column) {
        checkMoneyOperation(money, binary, false, line, column);
        return quantize(money, money.amount().multiply(exact.get()), line, column);
    }

    private static Money div(Money money, double binary, Supplier<BigDecimal> exact, int line, int column) {
        checkMoneyOperation(money, binary, true, line, column);
        BigDecimal scalar = exact.get();
        if (scalar.signum() == 0) throw arithmetic(1002, line, column, "division by zero");
        return quantize(money, money.amount().divide(scalar, money.amount().scale(), RoundingMode.HALF_EVEN), line, column);
    }

    private static void checkMoneyOperation(Money money, double factor, boolean division, int line, int column) {
        if (!Double.isFinite(factor)) throw arithmetic(1003, line, column, "money scale factor is not a number");
        if (Math.abs(factor) >= 0x1p63) throw arithmetic(1003, line, column, "money value is out of range");
        // Native parses the shortest binary64 decimal and trims to 18 fractional digits one digit at a time.
        BigDecimal scalar = new BigDecimal(GbPrint.formatDouble(factor));
        while (scalar.scale() > 18 && scalar.signum() != 0) {
            scalar = scalar.setScale(scalar.scale() - 1, RoundingMode.HALF_UP);
        }
        if (division && scalar.signum() == 0) throw arithmetic(1002, line, column, "division by zero");
        var units = BigDecimal.valueOf(money.units());
        // Native divides by the magnitude, checks the quotient, then applies the divisor's sign.
        BigDecimal result = division ? units.divide(scalar.abs(), 0, RoundingMode.HALF_EVEN)
                : units.multiply(scalar).setScale(0, RoundingMode.HALF_EVEN);
        try {
            long checked = result.longValueExact();
            if (division && scalar.signum() < 0) Math.negateExact(checked);
        } catch (ArithmeticException failure) {
            throw arithmetic(1003, line, column, "money value is out of range");
        }
    }

    private static Money combineMoney(Money left, Money right, boolean subtract, int line, int column) {
        try {
            return subtract ? left.subtract(right) : left.add(right);
        } catch (IllegalArgumentException | ArithmeticException failure) {
            throw arithmetic(1003, line, column, failure.getMessage());
        }
    }

    private static BigDecimal ratio(BigDecimal a, BigDecimal b) {
        return a.divide(b, MC);
    }

    private static double divide(double numerator, double denominator, int line, int column) {
        if (denominator == 0) throw arithmetic(1002, line, column, "division by zero");
        return numerator / denominator;
    }

    private static double logarithm(double argument, int line, int column) {
        if (argument <= 0) throw arithmetic(1003, line, column, "log of a non-positive number");
        return Math.log(argument);
    }

    private static GbNumber nativeNumber(Object original, BigDecimal value) {
        if (original instanceof GbNumber n) return n;
        return GbNumber.parse(value.toPlainString());
    }

    private static GbNumber nativeGrowth(GbNumber rate, GbNumber count) {
        if (rate.doubleValue() == 0) return INT_ONE;
        GbNumber base = nativeCalculate(INT_ONE, GbNumber.Operator.ADD, rate, 55, 22, "sum");
        return base.pow(count, code -> warnExactness(55, 9, "power", "integers"));
    }

    private static BigDecimal exactGrowth(BigDecimal rate, Periods n, GbNumber nativeGrowth) {
        if (nativeGrowth.kind() != GbNumber.Kind.INEXACT) return nativeGrowth.exactValue();
        if (nativeGrowth.doubleValue() == 0) return ZERO;
        if (n.exact == null) return ONE;
        return wholePower(ONE.add(rate), n.exact);
    }

    private static BigDecimal wholePower(BigDecimal base, BigDecimal exponent) {
        if (base.compareTo(ONE) == 0) return ONE;
        if (exponent.compareTo(BigDecimal.valueOf(999_999_999)) <= 0) return base.pow(exponent.intValueExact(), MC);
        BigDecimal result = ONE;
        for (BigInteger bits = exponent.toBigIntegerExact(); bits.signum() != 0; bits = bits.shiftRight(1)) {
            if (bits.testBit(0)) result = boundedPowerProduct(result, base);
            if (bits.bitLength() > 1) base = boundedPowerProduct(base, base);
        }
        return result;
    }

    private static BigDecimal boundedPowerProduct(BigDecimal a, BigDecimal b) {
        BigDecimal product = a.multiply(b, MC);
        int magnitude = product.precision() - product.scale();
        if (magnitude > 1000) return ONE.scaleByPowerOfTen(1000);
        if (magnitude < -1000) return ONE.scaleByPowerOfTen(-1000);
        return product;
    }

    private static double binaryPower(double base, double exponent) {
        return base == 1 ? 1 : Math.pow(base, exponent);
    }

    private enum Solver { PMT, PV, FV }

    private static Money solveMoney(Solver solver, Object rate, Object count, Object a, Object b, Object timing) {
        String who = "finance." + solver.name().toLowerCase(java.util.Locale.ROOT);
        BigDecimal r = checkedRate(rate, who);
        Periods n = periods(count, who);
        BigDecimal t = flag(timing, who);
        Pair amounts = pair(a, b, who);
        GbNumber nativeRate = nativeNumber(rate, r), nativeCount = nativeNumber(count, n.exact);
        GbNumber nativeGrowth = nativeGrowth(nativeRate, nativeCount);
        double g = nativeGrowth.doubleValue();
        Supplier<BigDecimal> exactGrowth = () -> exactGrowth(r, n, nativeGrowth);
        boolean zeroRate = r != null && r.signum() == 0;
        double af = zeroRate ? nativeCount.doubleValue() : nativeAnnuity(nativeRate, nativeGrowth, t);
        Supplier<BigDecimal> exactAnnuity = () -> zeroRate ? n.exact
                : ratio(exactGrowth.get().subtract(ONE), r).multiply(ONE.add(r.multiply(t)), MC);
        Money result = switch (solver) {
            case PMT -> div(combineMoney(mul(amounts.first, g, exactGrowth, 117, 26),
                    amounts.second, false, 117, 48), af, exactAnnuity, 117, 59);
            case PV -> div(combineMoney(mul(amounts.first, af, exactAnnuity, 127, 26),
                    amounts.second, false, 127, 31), g, exactGrowth, 127, 42);
            case FV -> combineMoney(mul(amounts.second, g, exactGrowth, 141, 26),
                    mul(amounts.first, af, exactAnnuity, 141, 58), false, 141, 48);
        };
        return switch (solver) {
            case PMT -> mul(result, ONE.negate(), 117, 65);
            case PV -> mul(result, ONE.negate(), 127, 65);
            case FV -> mul(result, ONE.negate(), 141, 64);
        };
    }

    private static double nativeAnnuity(GbNumber rate, GbNumber growth, BigDecimal timing) {
        GbNumber delta = nativeCalculate(growth, GbNumber.Operator.SUBTRACT, INT_ONE, 97, 32, "difference");
        double annuity = divide(delta.doubleValue(), rate.doubleValue(), 97, 37);
        GbNumber timedRate = nativeCalculate(rate, GbNumber.Operator.MULTIPLY,
                GbNumber.integer(timing.longValueExact()), 97, 51, "product");
        return annuity * nativeCalculate(INT_ONE, GbNumber.Operator.ADD, timedRate, 97, 47, "sum").doubleValue();
    }

    public static Money pmt(Object r, Object n, Object pv) { return pmt(r, n, pv, 0, "end"); }
    public static Money pmt(Object r, Object n, Object pv, Object fv) { return pmt(r, n, pv, fv, "end"); }
    public static Money pmt(Object r, Object n, Object pv, Object fv, Object timing) {
        return solveMoney(Solver.PMT, r, n, pv, fv, timing);
    }

    public static Money pv(Object r, Object n, Object pmt) { return pv(r, n, pmt, 0, "end"); }
    public static Money pv(Object r, Object n, Object pmt, Object fv) { return pv(r, n, pmt, fv, "end"); }
    public static Money pv(Object r, Object n, Object pmt, Object fv, Object timing) {
        return solveMoney(Solver.PV, r, n, pmt, fv, timing);
    }

    public static Money fv(Object r, Object n, Object pmt) { return fv(r, n, pmt, 0, "end"); }
    public static Money fv(Object r, Object n, Object pmt, Object pv) { return fv(r, n, pmt, pv, "end"); }
    public static Money fv(Object r, Object n, Object pmt, Object pv, Object timing) {
        return solveMoney(Solver.FV, r, n, pmt, pv, timing);
    }

    private static List<BigDecimal> displayedTerms(Object pmt, Object pv, Object fv, String who) {
        Pair amounts = pair(pmt, pv, who);
        Money balloon = pair(amounts.second, fv, who).second;
        return List.of(displayed(amounts.first), displayed(amounts.second), displayed(balloon));
    }

    private static BigDecimal displayed(Money money) {
        return new BigDecimal(money.toString());
    }

    private static double binary(Object original, BigDecimal validated) {
        return original instanceof GbNumber n ? n.doubleValue() : validated.doubleValue();
    }

    private static double onePlus(Object original, BigDecimal validated) {
        if (original instanceof GbNumber n && n.kind() == GbNumber.Kind.INEXACT) return 1 + n.doubleValue();
        return ONE.add(validated).doubleValue();
    }

    private static double timedRate(Object original, BigDecimal rate, BigDecimal timing) {
        return timing.signum() == 0 ? 1 + binary(original, rate) * 0 : onePlus(original, rate);
    }

    public static GbNumber nper(Object r, Object pmt, Object pv) { return nper(r, pmt, pv, 0, "end"); }
    public static GbNumber nper(Object r, Object pmt, Object pv, Object fv) { return nper(r, pmt, pv, fv, "end"); }
    public static GbNumber nper(Object rate, Object pmt, Object pv, Object fv, Object timing) {
        String who = "finance.nper";
        BigDecimal r = checkedRate(rate, who);
        BigDecimal t = flag(timing, who);
        var terms = displayedTerms(pmt, pv, fv, who);
        BigDecimal a = terms.get(0), p = terms.get(1), f = terms.get(2);
        if (a.signum() == 0) throw error(155, 13, who + " needs a non-zero payment");
        if (r != null && r.signum() == 0) return GbNumber.inexact(divide(p.add(f).negate().doubleValue(), a.doubleValue(), 158, 34));
        double br = binary(rate, r);
        double k = divide(timedRate(rate, r, t), br, 160, 47);
        double ak = a.doubleValue() * k;
        double denominator = p.doubleValue() + ak, numerator = ak - f.doubleValue();
        if (denominator == 0 || divide(numerator, denominator, 163, 32) <= 0) {
            throw error(164, 13, who + ": the payment never repays the present value at that rate");
        }
        double logRatio = logarithm(divide(numerator, denominator, 166, 26), 166, 16);
        double logGrowth = logarithm(onePlus(rate, r), 166, 37);
        return GbNumber.inexact(divide(logRatio, logGrowth, 166, 35));
    }

    public static GbNumber rate(Object n, Object pmt, Object pv) { return rate(n, pmt, pv, 0, "end"); }
    public static GbNumber rate(Object n, Object pmt, Object pv, Object fv) { return rate(n, pmt, pv, fv, "end"); }
    public static GbNumber rate(Object nper, Object pmt, Object pv, Object fv, Object timing) {
        String who = "finance.rate";
        Periods n = periods(nper, who);
        double t = flag(timing, who).doubleValue();
        var terms = displayedTerms(pmt, pv, fv, who);
        double a = terms.get(0).doubleValue(), p = terms.get(1).doubleValue(), f = terms.get(2).doubleValue();
        DoubleUnaryOperator residual = r -> r == 0
                ? n.exact == null ? p + a * n.binary() + f
                    : terms.get(1).add(terms.get(0).multiply(n.exact)).add(terms.get(2)).doubleValue()
                : tvmResidual(r, binaryPower(1 + r, n.binary()), a, p, f, 1 + r * t);
        double left = tvmResidual(FIRST.doubleValue(), binaryPower(ONE.add(FIRST).doubleValue(), n.binary()),
                a, p, f, ONE.add(FIRST.multiply(BigDecimal.valueOf(t))).doubleValue());
        if (left * residual.applyAsDouble(LAST.doubleValue()) > 0) {
            throw error(192, 13, who + ": no rate between -100% and 1000% balances these terms");
        }
        return GbNumber.inexact(bisect(FIRST.doubleValue(), LAST.doubleValue(), left, residual));
    }

    private static double tvmResidual(double r, double growth, double a, double p, double f, double timing) {
        return p * growth + a * divide(growth - 1, r, 213, 37) * timing + f;
    }

    public static GbNumber periodic(Object nominal, Object count) {
        String who = "finance.periodic";
        return GbNumber.inexact(divide(binary(nominal, checkedRate(nominal, who)), periods(count, who).binary(), 256, 31));
    }

    public static GbNumber effective(Object nominal, Object count) {
        String who = "finance.effective";
        BigDecimal r = checkedRate(nominal, who);
        double n = periods(count, who).binary();
        return GbNumber.inexact(binaryPower(1 + divide(binary(nominal, r), n, 263, 39), n) - 1);
    }

    public static GbNumber nominal(Object effective, Object count) {
        String who = "finance.nominal";
        BigDecimal r = checkedRate(effective, who);
        double n = periods(count, who).binary();
        return GbNumber.inexact((binaryPower(onePlus(effective, r), divide(1, n, 271, 45)) - 1) * n);
    }

    public static GbNumber continuous(Object effective) {
        return GbNumber.inexact(logarithm(onePlus(effective, checkedRate(effective, "finance.continuous")), 279, 16));
    }

    public static GbNumber fromContinuous(Object rate) {
        BigDecimal r = decimal(rate);
        if (r == null && !(rate instanceof GbNumber)) throw error(284, 13, "finance.from_continuous expects a rate as a number");
        return GbNumber.inexact(Math.exp(binary(rate, r)) - 1);
    }

    public static GbNumber yearFraction(Object from, Object to, Object convention) {
        return GbNumber.inexact(yearFraction(from, to, convention, false).doubleValue());
    }

    private static BigDecimal yearFraction(Object from, Object to, Object convention, boolean exact) {
        if (!(from instanceof GbDateTime start) || !(to instanceof GbDateTime finish)) {
            throw error(375, 13, "finance.year_fraction expects two dates");
        }
        if (conventionIs(convention, "actual/360", 377)) return days(start, finish, 360, 378);
        if (conventionIs(convention, "actual/365", 380)) return days(start, finish, 365, 381);
        LocalDate a = start.value().toLocalDate(), b = finish.value().toLocalDate();
        if (conventionIs(convention, "actual/actual", 383)) {
            if (a.getYear() == b.getYear()) return days(start, finish, a.lengthOfYear(), 361);
            var nextYear = GbDateTime.date(LocalDate.of(a.getYear() + 1, 1, 1), GbDateTime.Precision.DAY);
            var lastYear = GbDateTime.date(LocalDate.of(b.getYear(), 1, 1), GbDateTime.Precision.DAY);
            var first = days(start, nextYear, a.lengthOfYear(), 363);
            var last = days(lastYear, finish, b.lengthOfYear(), 367);
            if (exact) return first.add(BigDecimal.valueOf(Math.max(0, b.getYear() - a.getYear() - 1L))).add(last, MC);
            double total = first.doubleValue();
            for (int year = a.getYear() + 1; year < b.getYear(); year++) total += 1;
            return BigDecimal.valueOf(total + last.doubleValue());
        }
        if (conventionIs(convention, "30/360", 386)) {
            int d1 = a.getDayOfMonth(), d2 = b.getDayOfMonth();
            if (febEnd(a) && febEnd(b)) d2 = 30;
            if (febEnd(a) || d1 == 31) d1 = 30;
            if (d2 == 31 && d1 == 30) d2 = 30;
            long adjusted = 360L * (b.getYear() - a.getYear()) + 30L * (b.getMonthValue() - a.getMonthValue()) + d2 - d1;
            return ratio(BigDecimal.valueOf(adjusted), BigDecimal.valueOf(360));
        }
        throw error(389, 9, "finance.year_fraction: unknown convention \""
                + GbPrint.format(convention == null ? GbPrint.Missing.NOTHING : convention)
                + "\" -- use actual/360, actual/365, actual/actual or 30/360");
    }

    private static boolean conventionIs(Object convention, String expected, int line) {
        try {
            return GbOps.condition(GbOps.compare(EQ, convention, expected,
                            new Site("stdlib/finance.bas", line, 23)),
                    new Site("stdlib/finance.bas", line, 9));
        } catch (GbRuntimeException error) {
            throw arithmetic(error.code(), error.line(), error.column(), error.getMessage());
        }
    }

    private static boolean febEnd(LocalDate date) {
        return date.getMonthValue() == 2 && date.getDayOfMonth() == date.lengthOfMonth();
    }

    private static BigDecimal days(GbDateTime from, GbDateTime to, int basis, int line) {
        int span = GbOps.libraryCall("finance", "days", new Site("stdlib/finance.bas", line, 9),
                () -> Dates.daysBetween(from, to));
        return ratio(BigDecimal.valueOf(span), BigDecimal.valueOf(basis));
    }

    public static Money accrue(Object balance, Object annualRate, Object start, Object finish, Object convention) {
        BigDecimal rate = checkedRate(annualRate, "finance.accrue");
        if (!(balance instanceof Money money)) throw error(407, 13, "finance.accrue expects a money balance");
        BigDecimal fraction = yearFraction(start, finish, convention, true);
        if (fraction.signum() < 0) throw error(411, 13, "finance.accrue: the period ends before it starts");
        double nativeFraction = yearFraction(start, finish, convention, false).doubleValue();
        return mul(money, binary(annualRate, rate) * nativeFraction, () -> rate.multiply(fraction, MC), 413, 24);
    }

    private static List<?> nonempty(Object flows, String who) {
        if (!(flows instanceof List<?> list) || list.isEmpty()) {
            int line = switch (who) {
                case "finance.npv" -> 423;
                case "finance.irr" -> 472;
                default -> 594;
            };
            throw error(line, 13, who + " expects a non-empty array of money");
        }
        return list;
    }

    private static Money flow(Object flow, String who) {
        if (!(flow instanceof Money money)) {
            int line = switch (who) {
                case "finance.npv" -> 429;
                case "finance.irr" -> 477;
                default -> 601;
            };
            throw error(line, 17, who + " expects every flow to be money");
        }
        return money;
    }

    public static Money npv(Object rate, Object flows) {
        String who = "finance.npv";
        BigDecimal r = checkedRate(rate, who);
        var values = nonempty(flows, who);
        Money total = zero(flow(values.get(0), who));
        GbNumber nativeRate = nativeNumber(rate, r);
        for (int i = 0; i < values.size(); i++) {
            Money amount = flow(values.get(i), who);
            var periods = new Periods(BigDecimal.valueOf(i + 1L));
            GbNumber growth = nativeGrowth(nativeRate, GbNumber.integer(i + 1L));
            total = combineMoney(total, div(amount, growth.doubleValue(), () -> exactGrowth(r, periods, growth),
                    431, 32), false, 431, 27);
        }
        return total;
    }

    private static List<BigDecimal> offsets(List<?> values, Object dates, String who) {
        if (!(dates instanceof List<?> list) || list.size() != values.size()) throw error(597, 13, who + " expects one date per flow");
        List<BigDecimal> offsets = new ArrayList<>();
        GbDateTime first = null, previous = null;
        for (int i = 0; i < list.size(); i++) {
            flow(values.get(i), who);
            if (!(list.get(i) instanceof GbDateTime date)) throw error(604, 17, who + " expects every date to be a date");
            if (previous != null && date.compareTo(previous) < 0) throw error(607, 17, who + " expects the dates in ascending order");
            if (i == 0) first = date;
            offsets.add(days(first, date, 365, 617));
            previous = date;
        }
        return offsets;
    }

    public static Money xnpv(Object rate, Object flows, Object dates) {
        String who = "finance.xnpv";
        BigDecimal r = checkedRate(rate, who);
        var values = nonempty(flows, who);
        var offsets = offsets(values, dates, who);
        Money total = zero((Money) values.get(0));
        for (int i = 0; i < values.size(); i++) {
            var offset = offsets.get(i);
            double approximation = binaryPower(onePlus(rate, r), offset.doubleValue());
            Money discounted = div((Money) values.get(i), approximation,
                    () -> offset.signum() == 0 ? ONE : power(ONE.add(r), offset), 629, 40);
            total = combineMoney(total, discounted, false, 629, 27);
        }
        return total;
    }

    private static void printWarning(String message) {
        GbPrint.print(System.err, "warning: " + message + " at stdlib/finance.bas:577:13 [2100]");
    }

    public static GbNumber irr(Object flows) { return irr(flows, Finance::printWarning); }
    public static GbNumber irr(Object flows, Consumer<String> warning) {
        String who = "finance.irr";
        var values = nonempty(flows, who);
        List<BigDecimal> offsets = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) offsets.add(BigDecimal.valueOf(i));
        return flowRate(values, offsets, who, warning);
    }

    public static GbNumber xirr(Object flows, Object dates) { return xirr(flows, dates, Finance::printWarning); }
    public static GbNumber xirr(Object flows, Object dates, Consumer<String> warning) {
        String who = "finance.xirr";
        var values = nonempty(flows, who);
        return flowRate(values, offsets(values, dates, who), who, warning);
    }

    private static GbNumber flowRate(List<?> values, List<BigDecimal> offsets, String who, Consumer<String> warning) {
        var nums = values.stream().map(value -> displayed(flow(value, who))).toList();
        int previous = 0, changes = 0;
        for (var n : nums) {
            int sign = n.signum();
            if (sign == 0) continue;
            if (previous != 0 && sign != previous) changes++;
            previous = sign;
        }
        if (changes > 1) warning.accept(who + ": these flows change sign " + changes
                + " times, so more than one rate can satisfy them -- the one returned is a root, not necessarily the only one");
        DoubleUnaryOperator presentValue = growth -> {
            double total = 0;
            for (int i = 0; i < nums.size(); i++) {
                total += divide(nums.get(i).doubleValue(), binaryPower(growth, offsets.get(i).doubleValue()), 487, 37);
            }
            return total;
        };
        DoubleUnaryOperator residual = r -> presentValue.applyAsDouble(1 + r);
        double width = LAST.subtract(FIRST).doubleValue() / 400;
        double a = FIRST.doubleValue(), fa = presentValue.applyAsDouble(ONE.add(FIRST).doubleValue());
        for (int i = 1; i <= 400; i++) {
            double b = FIRST.doubleValue() + width * i;
            double fb = residual.applyAsDouble(b);
            if (fa == 0) return i == 1 ? GbNumber.parse(FIRST.toPlainString()) : GbNumber.inexact(a);
            if (fa * fb < 0) return GbNumber.inexact(bisect(a, b, fa, residual));
            a = b;
            fa = fb;
        }
        throw error(529, 13, who + ": no rate between -100% and 1000% makes these flows break even");
    }

    private static double bisect(double lo, double hi, double fLo, DoubleUnaryOperator residual) {
        for (int i = 0; i < 200; i++) {
            double mid = (lo + hi) / 2;
            double value = residual.applyAsDouble(mid);
            if (fLo * value <= 0) {
                hi = mid;
            } else {
                lo = mid;
                fLo = value;
            }
        }
        return (lo + hi) / 2;
    }

    public static List<Installment> schedule(Object rate, Object count, Object present) {
        String who = "finance.schedule";
        BigDecimal r = checkedRate(rate, who);
        Periods n = periods(count, who);
        if (!(present instanceof Money balance)) throw error(656, 13, who + " expects the present value as money");
        Money payment = mul(pmt(rate, count, balance), ONE.negate(), 661, 39);
        List<Installment> rows = new ArrayList<>();
        for (long i = 1; !n.past(i); i++) {
            Money interest = mul(balance, binary(rate, r), () -> r, 666, 32);
            Money due = n.endsAt(i) ? combineMoney(balance, interest, false, 670, 31) : payment;
            Money principal = combineMoney(due, interest, true, 672, 34);
            balance = combineMoney(balance, principal, true, 673, 31);
            rows.add(new Installment(i, due, interest, principal, balance));
        }
        return List.copyOf(rows);
    }

    private static Pair asset(Object cost, Object salvage, String who) {
        if (!(cost instanceof Money c) || !(salvage instanceof Money s)) {
            int line = switch (who) {
                case "finance.sln" -> 690;
                case "finance.syd" -> 703;
                default -> 715;
            };
            throw error(line, 13, who + " expects cost and salvage as money");
        }
        return new Pair(c, s);
    }

    public static Money sln(Object cost, Object salvage, Object life) {
        String who = "finance.sln";
        Periods n = periods(life, who);
        var terms = asset(cost, salvage, who);
        var depreciable = combineMoney(terms.first, terms.second, true, 692, 22);
        return div(depreciable, n.binary(), () -> n.exact, 692, 33);
    }

    public static Money syd(Object cost, Object salvage, Object life, Object period) {
        String who = "finance.syd";
        Periods n = periods(life, who), p = periods(period, who);
        if (p.exceeds(n)) throw error(700, 13, who + ": the period is past the asset's life");
        var terms = asset(cost, salvage, who);
        warnSydOverflow(life);
        double nativeDigits = n.binary() * (n.binary() + 1) / 2;
        var depreciable = combineMoney(terms.first, terms.second, true, 706, 22);
        double nativeFactor = divide(n.binary() - p.binary() + 1, nativeDigits, 706, 56);
        return mul(depreciable, nativeFactor, () -> {
            BigDecimal digits = n.exact.multiply(n.exact.add(ONE)).divide(TWO);
            return ratio(n.exact.subtract(p.exact).add(ONE), digits);
        }, 706, 33);
    }

    private static void warnSydOverflow(Object life) {
        long value;
        if (life instanceof Integer n) value = n;
        else if (life instanceof Long n) value = n;
        else if (life instanceof GbNumber n && n.kind() == GbNumber.Kind.INTEGER) value = n.exactValue().longValueExact();
        else return;
        GbNumber years = GbNumber.integer(value);
        GbNumber next = nativeCalculate(years, GbNumber.Operator.ADD, INT_ONE, 705, 31, "sum");
        nativeCalculate(years, GbNumber.Operator.MULTIPLY, next, 705, 23, "product");
    }

    private static GbNumber nativeCalculate(GbNumber left, GbNumber.Operator operation, GbNumber right,
            int line, int column, String name) {
        String kind = left.kind() == GbNumber.Kind.INTEGER && right.kind() == GbNumber.Kind.INTEGER
                ? "integers" : "numbers";
        return left.calculate(operation, right, code -> warnExactness(line, column, name, kind));
    }

    private static void warnExactness(int line, int column, String operation, String kind) {
        if (EXACTNESS_WARNING_SITES.add(line * 1000 + column)) {
            GbPrint.print(System.err, "warning: this " + operation
                    + " of two exact " + kind + " does not fit a whole number the runtime can hold,"
                    + " so the answer is approximate from here on at stdlib/finance.bas:" + line + ":" + column + " [2112]");
        }
    }

    public static Money ddb(Object cost, Object salvage, Object life, Object period) {
        String who = "finance.ddb";
        Periods n = periods(life, who), p = periods(period, who);
        var terms = asset(cost, salvage, who);
        double nativeRate = divide(2, n.binary(), 717, 18);
        BigDecimal rate = n.exact == null ? ZERO : ratio(TWO, n.exact);
        Money book = terms.first, zero = zero(book), charge = zero;
        for (long i = 1; !p.past(i); i++) {
            charge = mul(book, nativeRate, () -> rate, 722, 27);
            Money floor = combineMoney(book, terms.second, true, 723, 31);
            if (charge.compareTo(floor) > 0) charge = floor;
            if (charge.compareTo(zero) < 0) charge = zero;
            if (charge.units() == 0) return charge;
            book = combineMoney(book, charge, true, 730, 25);
        }
        return charge;
    }

    private static BigDecimal power(BigDecimal base, BigDecimal exponent) {
        if (exponent.stripTrailingZeros().scale() <= 0) return wholePower(base, exponent);
        return GbDecimalMath.exp(log(base).multiply(exponent, MC));
    }

    private static BigDecimal log(BigDecimal x) {
        int power = 0;
        while (x.compareTo(TWO) > 0) {
            x = ratio(x, TWO);
            power++;
        }
        while (x.compareTo(ONE) < 0) {
            x = x.multiply(TWO, MC);
            power--;
        }
        BigDecimal y = ratio(x.subtract(ONE), x.add(ONE)), y2 = y.multiply(y, MC);
        BigDecimal sum = ZERO, term = y;
        for (int odd = 1; term.abs().compareTo(EPS) > 0; odd += 2) {
            sum = sum.add(ratio(term, BigDecimal.valueOf(odd)), MC);
            term = term.multiply(y2, MC);
        }
        return sum.multiply(TWO, MC).add(LN2.multiply(BigDecimal.valueOf(power), MC), MC);
    }

}
