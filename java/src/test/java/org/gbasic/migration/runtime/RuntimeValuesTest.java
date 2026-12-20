package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbDateTime.Precision.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.*;
import static org.junit.jupiter.api.Assertions.*;

class RuntimeValuesTest {
    @Test
    void decimalSourcePreservesDigitsPastBinary64Precision() {
        GbNumber value = GbNumber.parse(" +900719925474099.3000 ");
        assertEquals(GbNumber.Kind.DECIMAL, value.kind());
        assertEquals(new BigDecimal("900719925474099.3"), value.exactValue());
        assertEquals("-0", GbNumber.parse("-0.000").toString());
    }

    @Test
    void moneyMultiplicationKeepsExactScalarAboveTwoToThe53rd() {
        Money microDollar = Money.of("USD", "0.000001");
        assertEquals("9007199254.740993", microDollar.multiply(GbNumber.parse("9007199254740993")).text());
        assertEquals("0.000003", microDollar.multiply(GbNumber.parse("3")).text());
    }

    @Test
    void powerPreservesExactKindsAndWarnsOnlyOnIntegerOverflow() {
        List<Integer> warnings = new ArrayList<>();
        var two = GbNumber.integer(2);
        var exact = two.pow(GbNumber.integer(62), warnings::add);
        assertEquals(GbNumber.Kind.INTEGER, exact.kind());
        assertEquals("4611686018427387904", exact.toString());
        assertEquals(GbNumber.Kind.INEXACT, two.pow(GbNumber.integer(63), warnings::add).kind());
        assertEquals(GbNumber.Kind.INEXACT, two.pow(GbNumber.parse("63.0"), warnings::add).kind());
        assertEquals("0.5", two.pow(GbNumber.integer(-1), warnings::add).toString());

        var decimal = GbNumber.parse("1.05");
        var compounded = decimal.pow(GbNumber.integer(3), warnings::add);
        assertEquals(GbNumber.Kind.DECIMAL, compounded.kind());
        assertEquals("1.157625", compounded.toString());
        assertEquals(GbNumber.Kind.INEXACT, decimal.pow(GbNumber.integer(12), warnings::add).kind());
        assertEquals(List.of(2112), warnings);
    }

    @Test
    void exactNumberKindsAndRendering() {
        List<Integer> warnings = new ArrayList<>();
        GbNumber tenth = GbNumber.parse("0.10");
        GbNumber two = GbNumber.parse("2.0");
        assertEquals(GbNumber.Kind.DECIMAL, two.kind());
        assertEquals("2", two.toString());
        assertEquals("0.3", tenth.calculate(ADD, GbNumber.parse("0.2"), warnings::add).toString());
        assertEquals("0.65", GbNumber.parse(".75").calculate(SUBTRACT, tenth, warnings::add).toString());
        assertEquals("0.2", two.calculate(MULTIPLY, tenth, warnings::add).toString());
        assertEquals(GbNumber.Kind.DECIMAL, GbNumber.parse("1.5")
                .calculate(MULTIPLY, GbNumber.integer(2), warnings::add).kind());
        assertEquals("-0", GbNumber.parse("-0.0").toString());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("1e0").kind());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("9223372036854775808").kind());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("-922337203685477580.8").kind());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("0.0000000000000000001").kind());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("1").divide(two).kind());
        assertThrows(ArithmeticException.class, () -> two.divide(GbNumber.integer(0)));
        assertThrows(ArithmeticException.class, () -> GbNumber.inexact(2).exactValue());
        assertThrows(NumberFormatException.class, () -> GbNumber.parse("2.2.2"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void exactLossAndComparisonsUseSourceRules() {
        List<Integer> warnings = new ArrayList<>();
        GbNumber max = GbNumber.integer(Long.MAX_VALUE);
        GbNumber one = GbNumber.integer(1);
        assertEquals(GbNumber.Kind.INEXACT, max.calculate(ADD, one, warnings::add).kind());
        assertEquals(GbNumber.Kind.INEXACT,
                max.calculate(SUBTRACT, GbNumber.parse(".1"), warnings::add).kind());
        assertEquals(GbNumber.Kind.INEXACT, GbNumber.parse("0.000000000000000001")
                .calculate(MULTIPLY, GbNumber.parse("0.01"), warnings::add).kind());
        assertEquals(GbNumber.Kind.DECIMAL, GbNumber.parse("1.0")
                .calculate(MULTIPLY, GbNumber.parse("0.000000000000000001"), warnings::add).kind());
        assertEquals(GbNumber.Kind.INEXACT, one.calculate(MULTIPLY, GbNumber.inexact(2), warnings::add).kind());
        assertEquals("2", GbNumber.integer(3).calculate(SUBTRACT, one, warnings::add).toString());
        assertEquals("6", GbNumber.integer(3).calculate(MULTIPLY, GbNumber.integer(2), warnings::add).toString());
        assertEquals(List.of(2112, 2112), warnings);

        GbNumber large = GbNumber.integer(9007199254740993L);
        GbNumber binary = GbNumber.inexact(9007199254740992.0);
        assertEquals(GbNumber.Order.GREATER, large.compare(binary));
        assertEquals(GbNumber.Order.LESS, binary.compare(large));
        assertEquals(GbNumber.Order.LESS, GbNumber.parse(".1").compare(GbNumber.parse(".10000000000000001")));
        assertEquals(GbNumber.Order.EQUAL, GbNumber.parse(".1").compare(GbNumber.inexact(.1)));
        assertEquals(GbNumber.Order.UNORDERED, one.compare(GbNumber.inexact(Double.NaN)));
        assertEquals(GbNumber.Order.LESS, one.compare(GbNumber.inexact(Double.POSITIVE_INFINITY)));
    }

    @Test
    void moneyKeepsGuardDigitsAndChecksScaleCurrencyAndOverflow() {
        Money.Unit usd = Money.Unit.iso("USD");
        Money price = Money.of(usd, "19.95000000");
        Money tax = price.multiply(GbNumber.parse(".08"));
        assertEquals("21.55", price.add(tax).toString());
        assertEquals(price, price.add(tax).subtract(tax));
        assertEquals("1.596000", tax.text());
        assertEquals("1.59600000", tax.text(8));
        assertEquals("0.333333", Money.of("USD", "1").divide(GbNumber.integer(3)).text());
        assertEquals("0.00", Money.of("USD", "-0.005").toString());
        assertEquals("0.12", Money.of("USD", ".125").toString());
        assertEquals("0.13", Money.of("USD", ".1251").toString());
        assertEquals("0.123457", Money.of(usd, GbNumber.parse(".1234566")).text());
        assertEquals("0.123457", Money.of(usd, GbNumber.inexact(.1234566)).text());
        assertEquals("20", Money.of("JPY", "19.95").toString());
        assertEquals("19.950", Money.of("KWD", "19.95").toString());
        assertEquals("0.53", Money.of("USD", "100").multiply(GbNumber.inexact(0.0053083890593224915)).toString());
        Money fourTrillion = Money.of("USD", "4000000000000");
        GbNumber exactTick = GbNumber.parse("1.0000000000000001");
        Money scaledUp = fourTrillion.multiply(exactTick);
        assertEquals("4000000000000.000400", scaledUp.text());
        assertEquals("4000000000000.000000", scaledUp.divide(exactTick).text());
        assertTrue(tax.compareTo(price) < 0);

        Money eur = Money.of("EUR", "19.95");
        assertNotEquals(price, eur);
        assertThrows(IllegalArgumentException.class, () -> price.add(eur));
        assertThrows(IllegalArgumentException.class, () -> price.compareTo(eur));
        assertThrows(IllegalArgumentException.class, () -> new Money.Unit("usd", 2));
        assertThrows(IllegalArgumentException.class, () -> new Money.Unit("USD", 9));
        assertThrows(IllegalArgumentException.class, () -> tax.text(19));
        assertThrows(NumberFormatException.class, () -> Money.of("USD", "1e3"));
        assertThrows(ArithmeticException.class, () -> Money.of("USD", "1.2345678"));
        Money ceiling = Money.of("USD", "9223372036854.775807");
        assertEquals(Long.MAX_VALUE, ceiling.units());
        assertEquals("money value is out of range", assertThrows(ArithmeticException.class,
                () -> ceiling.add(Money.of("USD", "0.000001"))).getMessage());
        assertThrows(ArithmeticException.class, () -> price.divide(GbNumber.integer(0)));
        assertThrows(ArithmeticException.class, () -> price.multiply(GbNumber.inexact(Double.NaN)));
        assertThrows(ArithmeticException.class, () -> price.multiply(GbNumber.inexact(1e25)));
    }

    @Test
    void calendarPrecisionAndFormattingMatchExamples() {
        LocalDate jan31 = LocalDate.of(2026, 1, 31);
        GbDateTime date = GbDateTime.date(jan31, DAY);
        assertEquals("2026", GbDateTime.date(jan31, YEAR).toString());
        assertEquals("2026-01", GbDateTime.date(jan31, MONTH).toString());
        assertEquals("2026-01-31 00", GbDateTime.date(jan31, HOUR).toString());
        assertEquals("2026-02-28", date.plus(new GbDuration(0, 1, 0, 0, 0, 0, 0)).toString());
        assertEquals("2025-02-28", GbDateTime.date(LocalDate.of(2024, 2, 29), DAY)
                .plus(new GbDuration(1, 0, 0, 0, 0, 0, 0)).toString());
        GbDuration negative = new GbDuration(0, 0, 0, 0, -1, -30, 0);
        assertEquals("-1 hour -30 minutes", negative.toString());
        assertEquals(-5400L, negative.totalSeconds());
        assertEquals("2026-01-30 22:30:00", date.plus(negative).toString());
        assertEquals("2026-01-31 09:30", new GbDateTime(LocalDateTime.of(2026, 1, 31, 9, 30), MINUTE, false)
                .toString());
        assertEquals("07:00", GbDateTime.time(LocalTime.of(7, 0), MINUTE).toString());
        assertEquals("05:30:00", GbDateTime.time(LocalTime.of(7, 0), MINUTE).plus(negative).toString());
        assertEquals("2026-03-15 14:00:00", GbDateTime.utc(Instant.parse("2026-03-15T09:00:00-05:00")).toString());
        assertEquals("0 seconds", new GbDuration(0, 0, 0, 0, 0, 0, 0).toString());
        assertThrows(IllegalArgumentException.class, () -> GbDateTime.time(LocalTime.NOON, DAY));
        assertThrows(ArithmeticException.class, () -> new GbDuration(0, 1, 0, 0, 0, 0, 0).totalSeconds());
    }

    @Test
    void compoundDisplayIsOrderedAndBinary64UsesSourceSpellings() {
        LinkedHashMap<String, Object> record = new LinkedHashMap<>();
        record.put("z", List.of("é\n\r\t\0\"\\", GbPrint.Missing.NOTHING, GbPrint.Missing.UNKNOWN));
        record.put("a", List.of(7, 8L, true, GbNumber.parse(".3"), .2, Money.of("USD", "1"), List.of()));
        assertEquals("{\"z\":[\"é\\n\\r\\t\\u0000\\\"\\\\\",nothing,unknown],\"a\":[7,8,true,0.3,0.2,1.00,[]]}",
                GbPrint.format(record));
        assertEquals("raw\0\n", GbPrint.format("raw\0\n"));
        assertEquals("1e-05", GbPrint.formatDouble(0.00001));
        assertEquals("0.0001", GbPrint.formatDouble(0.0001));
        assertEquals("9007199254740991", GbPrint.formatDouble(9007199254740991.0));
        assertEquals("1e+20", GbPrint.formatDouble(1e20));
        assertEquals("5e-324", GbPrint.formatDouble(Double.MIN_VALUE));
        assertEquals("nan", GbPrint.formatDouble(Double.NaN));
        assertEquals("-nan", GbPrint.formatDouble(Double.longBitsToDouble(0xfff8000000000000L)));
        assertEquals("inf", GbPrint.formatDouble(Double.POSITIVE_INFINITY));
        assertEquals("-inf", GbPrint.formatDouble(Double.NEGATIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> GbPrint.format(new Object()));
    }
}
