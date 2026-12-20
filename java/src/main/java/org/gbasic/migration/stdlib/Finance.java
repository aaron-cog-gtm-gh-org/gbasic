package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDecimalMath;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import static java.math.BigDecimal.ONE;
import static java.math.BigDecimal.ZERO;

public final class Finance {
    private static final MathContext MC = MathContext.DECIMAL128;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal LAST = BigDecimal.TEN;
    private static final BigDecimal FIRST = new BigDecimal("-0.999999");
    private static final BigDecimal EPS = new BigDecimal("1e-36");
    private static final BigDecimal LN2 = new BigDecimal("0.6931471805599453094172321214581766");

    private Finance() {}

    public record Installment(int period, Money payment, Money interest, Money principal, Money balance) {}

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal number) return number;
        if (value instanceof GbNumber number) {
            return number.kind() == GbNumber.Kind.INEXACT ? new BigDecimal(number.toString()) : number.exactValue();
        }
        if (value instanceof Integer number) return BigDecimal.valueOf(number);
        if (value instanceof Long number) return BigDecimal.valueOf(number);
        return null;
    }

    private static BigDecimal checkedRate(Object value, String who) {
        BigDecimal rate = decimal(value);
        if (rate == null) throw new GbError(who + " expects the period rate as a number (0.05 is 5%)");
        if (rate.compareTo(ONE.negate()) <= 0) throw new GbError(who + " needs a period rate above -100%");
        return rate;
    }

    private static int periods(Object value, String who) {
        BigDecimal n = decimal(value);
        if (n != null && n.signum() > 0 && n.stripTrailingZeros().scale() <= 0) return n.intValueExact();
        throw new GbError(who + " expects a whole number of periods, 1 or more");
    }

    private static BigDecimal flag(Object timing, String who) {
        if ("end".equals(timing)) return ZERO;
        if ("begin".equals(timing)) return ONE;
        throw new GbError(who + " expects timing of \"end\" or \"begin\"");
    }

    private record Pair(Money first, Money second) {}

    private static Pair pair(Object first, Object second, String who) {
        if (first instanceof Money a && second instanceof Money b) return new Pair(a, b);
        if (first instanceof Money a && isZero(second)) return new Pair(a, zero(a));
        if (second instanceof Money b && isZero(first)) return new Pair(zero(b), b);
        if (!(first instanceof Money) && !(second instanceof Money)) throw new GbError(who + " needs at least one amount as money");
        throw new GbError(who + " expects money, or 0, for each amount");
    }

    private static boolean isZero(Object value) {
        BigDecimal number = decimal(value);
        return number != null && number.signum() == 0;
    }

    private static Money zero(Money currency) {
        return new Money(currency.currency(), 0);
    }

    private static Money quantize(Money model, BigDecimal value) {
        int scale = model.amount().scale();
        try {
            return new Money(model.currency(), value.setScale(scale, RoundingMode.HALF_EVEN).unscaledValue().longValueExact());
        } catch (ArithmeticException failure) {
            throw new GbError("money value is out of range");
        }
    }

    private static Money mul(Money money, BigDecimal scalar) {
        return quantize(money, money.amount().multiply(scalar));
    }

    private static Money div(Money money, BigDecimal scalar) {
        if (scalar.signum() == 0) throw new GbError("division by zero");
        return quantize(money, money.amount().divide(scalar, money.amount().scale(), RoundingMode.HALF_EVEN));
    }

    private static BigDecimal ratio(BigDecimal a, BigDecimal b) {
        return a.divide(b, MC);
    }

    private static BigDecimal growth(BigDecimal r, int n) {
        return r.signum() == 0 ? ONE : ONE.add(r).pow(n, MC);
    }

    private static BigDecimal annuity(BigDecimal r, int n, BigDecimal t) {
        return r.signum() == 0 ? BigDecimal.valueOf(n)
                : ratio(growth(r, n).subtract(ONE), r).multiply(ONE.add(r.multiply(t)), MC);
    }

    private enum Solver { PMT, PV, FV }

    private static Money solveMoney(Solver solver, Object rate, Object count, Object a, Object b, Object timing) {
        String who = "finance." + solver.name().toLowerCase(java.util.Locale.ROOT);
        BigDecimal r = checkedRate(rate, who);
        int n = periods(count, who);
        BigDecimal t = flag(timing, who);
        Pair amounts = pair(a, b, who);
        BigDecimal af = annuity(r, n, t);
        BigDecimal g = growth(r, n);
        Money result = switch (solver) {
            case PMT -> div(mul(amounts.first, g).add(amounts.second), af);
            case PV -> div(mul(amounts.first, af).add(amounts.second), g);
            case FV -> mul(amounts.second, g).add(mul(amounts.first, af));
        };
        return mul(result, ONE.negate());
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

    public static BigDecimal nper(Object r, Object pmt, Object pv) { return nper(r, pmt, pv, 0, "end"); }
    public static BigDecimal nper(Object r, Object pmt, Object pv, Object fv) { return nper(r, pmt, pv, fv, "end"); }
    public static BigDecimal nper(Object rate, Object pmt, Object pv, Object fv, Object timing) {
        String who = "finance.nper";
        BigDecimal r = checkedRate(rate, who);
        BigDecimal t = flag(timing, who);
        var terms = displayedTerms(pmt, pv, fv, who);
        BigDecimal a = terms.get(0), p = terms.get(1), f = terms.get(2);
        if (a.signum() == 0) throw new GbError(who + " needs a non-zero payment");
        if (r.signum() == 0) return ratio(p.add(f).negate(), a);
        BigDecimal ak = a.multiply(ratio(ONE.add(r.multiply(t)), r), MC);
        BigDecimal denominator = p.add(ak), numerator = ak.subtract(f);
        if (denominator.signum() * numerator.signum() <= 0) {
            throw new GbError(who + ": the payment never repays the present value at that rate");
        }
        return ratio(log(ratio(numerator, denominator)), log(ONE.add(r)));
    }

    public static BigDecimal rate(Object n, Object pmt, Object pv) { return rate(n, pmt, pv, 0, "end"); }
    public static BigDecimal rate(Object n, Object pmt, Object pv, Object fv) { return rate(n, pmt, pv, fv, "end"); }
    public static BigDecimal rate(Object nper, Object pmt, Object pv, Object fv, Object timing) {
        String who = "finance.rate";
        int n = periods(nper, who);
        BigDecimal t = flag(timing, who);
        var terms = displayedTerms(pmt, pv, fv, who);
        UnaryOperator<BigDecimal> residual = r -> terms.get(1).multiply(growth(r, n), MC)
                .add(terms.get(0).multiply(annuity(r, n, t), MC), MC).add(terms.get(2), MC);
        BigDecimal left = residual.apply(FIRST);
        if (left.signum() * residual.apply(LAST).signum() > 0) {
            throw new GbError(who + ": no rate between -100% and 1000% balances these terms");
        }
        return bisect(FIRST, LAST, left, residual);
    }

    public static BigDecimal periodic(Object nominal, Object count) {
        String who = "finance.periodic";
        return ratio(checkedRate(nominal, who), BigDecimal.valueOf(periods(count, who)));
    }

    public static BigDecimal effective(Object nominal, Object count) {
        String who = "finance.effective";
        BigDecimal r = checkedRate(nominal, who);
        int n = periods(count, who);
        return growth(ratio(r, BigDecimal.valueOf(n)), n).subtract(ONE);
    }

    public static BigDecimal nominal(Object effective, Object count) {
        String who = "finance.nominal";
        BigDecimal r = checkedRate(effective, who);
        BigDecimal n = BigDecimal.valueOf(periods(count, who));
        return power(ONE.add(r), ratio(ONE, n)).subtract(ONE).multiply(n, MC);
    }

    public static BigDecimal continuous(Object effective) {
        return log(ONE.add(checkedRate(effective, "finance.continuous")));
    }

    public static BigDecimal fromContinuous(Object rate) {
        BigDecimal r = decimal(rate);
        if (r == null) throw new GbError("finance.from_continuous expects a rate as a number");
        return GbDecimalMath.exp(r).subtract(ONE);
    }

    public static BigDecimal yearFraction(Object from, Object to, Object convention) {
        if (!(from instanceof GbDateTime start) || !(to instanceof GbDateTime finish)) {
            throw new GbError("finance.year_fraction expects two dates");
        }
        if ("actual/360".equals(convention)) return days(start, finish, 360);
        if ("actual/365".equals(convention)) return days(start, finish, 365);
        LocalDate a = start.value().toLocalDate(), b = finish.value().toLocalDate();
        if ("actual/actual".equals(convention)) {
            if (a.getYear() == b.getYear()) return days(start, finish, a.lengthOfYear());
            var nextYear = GbDateTime.date(LocalDate.of(a.getYear() + 1, 1, 1), GbDateTime.Precision.DAY);
            var lastYear = GbDateTime.date(LocalDate.of(b.getYear(), 1, 1), GbDateTime.Precision.DAY);
            return days(start, nextYear, a.lengthOfYear())
                    .add(BigDecimal.valueOf(Math.max(0, b.getYear() - a.getYear() - 1L)))
                    .add(days(lastYear, finish, b.lengthOfYear()), MC);
        }
        if ("30/360".equals(convention)) {
            int d1 = a.getDayOfMonth(), d2 = b.getDayOfMonth();
            if (febEnd(a) && febEnd(b)) d2 = 30;
            if (febEnd(a) || d1 == 31) d1 = 30;
            if (d2 == 31 && d1 == 30) d2 = 30;
            long adjusted = 360L * (b.getYear() - a.getYear()) + 30L * (b.getMonthValue() - a.getMonthValue()) + d2 - d1;
            return ratio(BigDecimal.valueOf(adjusted), BigDecimal.valueOf(360));
        }
        throw new GbError("finance.year_fraction: unknown convention \"" + GbPrint.format(convention)
                + "\" -- use actual/360, actual/365, actual/actual or 30/360");
    }

    private static boolean febEnd(LocalDate date) {
        return date.getMonthValue() == 2 && date.getDayOfMonth() == date.lengthOfMonth();
    }

    private static BigDecimal days(GbDateTime from, GbDateTime to, int basis) {
        return ratio(BigDecimal.valueOf(Dates.daysBetween(from, to)), BigDecimal.valueOf(basis));
    }

    public static Money accrue(Object balance, Object annualRate, Object start, Object finish, Object convention) {
        BigDecimal rate = checkedRate(annualRate, "finance.accrue");
        if (!(balance instanceof Money money)) throw new GbError("finance.accrue expects a money balance");
        BigDecimal fraction = yearFraction(start, finish, convention);
        if (fraction.signum() < 0) throw new GbError("finance.accrue: the period ends before it starts");
        return mul(money, rate.multiply(fraction, MC));
    }

    private static List<?> nonempty(Object flows, String who) {
        if (!(flows instanceof List<?> list) || list.isEmpty()) throw new GbError(who + " expects a non-empty array of money");
        return list;
    }

    private static Money flow(Object flow, String who) {
        if (!(flow instanceof Money money)) throw new GbError(who + " expects every flow to be money");
        return money;
    }

    public static Money npv(Object rate, Object flows) {
        String who = "finance.npv";
        BigDecimal r = checkedRate(rate, who);
        var values = nonempty(flows, who);
        Money total = zero(flow(values.get(0), who));
        for (int i = 0; i < values.size(); i++) total = total.add(div(flow(values.get(i), who), growth(r, i + 1)));
        return total;
    }

    private static List<BigDecimal> offsets(List<?> values, Object dates, String who) {
        if (!(dates instanceof List<?> list) || list.size() != values.size()) throw new GbError(who + " expects one date per flow");
        List<BigDecimal> offsets = new ArrayList<>();
        GbDateTime first = null, previous = null;
        for (int i = 0; i < list.size(); i++) {
            flow(values.get(i), who);
            if (!(list.get(i) instanceof GbDateTime date)) throw new GbError(who + " expects every date to be a date");
            if (previous != null && date.compareTo(previous) < 0) throw new GbError(who + " expects the dates in ascending order");
            if (i == 0) first = date;
            offsets.add(days(first, date, 365));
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
        for (int i = 0; i < values.size(); i++) total = total.add(div((Money) values.get(i), power(ONE.add(r), offsets.get(i))));
        return total;
    }

    private static void printWarning(String message) {
        GbPrint.print(System.err, "warning: " + message + " at stdlib/finance.bas:577:13 [2100]");
    }

    public static BigDecimal irr(Object flows) { return irr(flows, Finance::printWarning); }
    public static BigDecimal irr(Object flows, Consumer<String> warning) {
        String who = "finance.irr";
        var values = nonempty(flows, who);
        List<BigDecimal> offsets = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) offsets.add(BigDecimal.valueOf(i));
        return flowRate(values, offsets, who, warning);
    }

    public static BigDecimal xirr(Object flows, Object dates) { return xirr(flows, dates, Finance::printWarning); }
    public static BigDecimal xirr(Object flows, Object dates, Consumer<String> warning) {
        String who = "finance.xirr";
        var values = nonempty(flows, who);
        return flowRate(values, offsets(values, dates, who), who, warning);
    }

    private static BigDecimal flowRate(List<?> values, List<BigDecimal> offsets, String who, Consumer<String> warning) {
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
        UnaryOperator<BigDecimal> residual = r -> {
            BigDecimal total = ZERO;
            for (int i = 0; i < nums.size(); i++) total = total.add(ratio(nums.get(i), power(ONE.add(r), offsets.get(i))), MC);
            return total;
        };
        BigDecimal width = ratio(LAST.subtract(FIRST), BigDecimal.valueOf(400));
        BigDecimal a = FIRST, fa = residual.apply(a);
        for (int i = 1; i <= 400; i++) {
            BigDecimal b = FIRST.add(width.multiply(BigDecimal.valueOf(i)));
            BigDecimal fb = residual.apply(b);
            if (fa.signum() == 0) return a;
            if (fa.signum() * fb.signum() < 0) return bisect(a, b, fa, residual);
            a = b;
            fa = fb;
        }
        throw new GbError(who + ": no rate between -100% and 1000% makes these flows break even");
    }

    private static BigDecimal bisect(BigDecimal lo, BigDecimal hi, BigDecimal fLo, UnaryOperator<BigDecimal> residual) {
        for (int i = 0; i < 200; i++) {
            BigDecimal mid = ratio(lo.add(hi), TWO);
            BigDecimal value = residual.apply(mid);
            if (fLo.signum() * value.signum() <= 0) {
                hi = mid;
            } else {
                lo = mid;
                fLo = value;
            }
        }
        return ratio(lo.add(hi), TWO);
    }

    public static List<Installment> schedule(Object rate, Object count, Object present) {
        String who = "finance.schedule";
        BigDecimal r = checkedRate(rate, who);
        int n = periods(count, who);
        if (!(present instanceof Money balance)) throw new GbError(who + " expects the present value as money");
        Money payment = mul(pmt(r, n, balance), ONE.negate());
        List<Installment> rows = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            Money interest = mul(balance, r);
            Money due = i == n ? balance.add(interest) : payment;
            Money principal = due.subtract(interest);
            balance = balance.subtract(principal);
            rows.add(new Installment(i, due, interest, principal, balance));
        }
        return List.copyOf(rows);
    }

    private static Pair asset(Object cost, Object salvage, String who) {
        if (!(cost instanceof Money c) || !(salvage instanceof Money s)) throw new GbError(who + " expects cost and salvage as money");
        return new Pair(c, s);
    }

    public static Money sln(Object cost, Object salvage, Object life) {
        String who = "finance.sln";
        int n = periods(life, who);
        var terms = asset(cost, salvage, who);
        return div(terms.first.subtract(terms.second), BigDecimal.valueOf(n));
    }

    public static Money syd(Object cost, Object salvage, Object life, Object period) {
        String who = "finance.syd";
        int n = periods(life, who), p = periods(period, who);
        if (p > n) throw new GbError(who + ": the period is past the asset's life");
        var terms = asset(cost, salvage, who);
        BigDecimal digits = BigDecimal.valueOf(n * (n + 1L) / 2);
        return mul(terms.first.subtract(terms.second), ratio(BigDecimal.valueOf(n - p + 1L), digits));
    }

    public static Money ddb(Object cost, Object salvage, Object life, Object period) {
        String who = "finance.ddb";
        int n = periods(life, who), p = periods(period, who);
        var terms = asset(cost, salvage, who);
        BigDecimal rate = ratio(TWO, BigDecimal.valueOf(n));
        Money book = terms.first, zero = zero(book), charge = zero;
        for (int i = 0; i < p; i++) {
            charge = mul(book, rate);
            Money floor = book.subtract(terms.second);
            if (charge.compareTo(floor) > 0) charge = floor;
            if (charge.compareTo(zero) < 0) charge = zero;
            book = book.subtract(charge);
        }
        return charge;
    }

    private static BigDecimal power(BigDecimal base, BigDecimal exponent) {
        if (exponent.stripTrailingZeros().scale() <= 0) return base.pow(exponent.intValueExact(), MC);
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
