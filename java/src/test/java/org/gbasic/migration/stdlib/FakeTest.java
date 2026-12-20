package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FakeTest {
    private static final GbDateTime FRIDAY = GbDateTime.parseCivil("2026-01-02");
    private static final GbDateTime SATURDAY = GbDateTime.parseCivil("2026-01-03");

    @Test
    void lognormalRefusalCarriesNativeSourceLocation() {
        var error = assertThrows(GbError.class, () -> Fake.lognormal(2026, 0, 0, 1));
        assertEquals("stdlib/fake.bas:96:13: fake.lognormal needs a positive median",
                error.source() + ":" + error.line() + ":" + error.column() + ": " + error.getMessage());
    }

    @Test
    void rawLognormalStaysWithinOneUlpOfNativeAtLibmRoundingBoundary() {
        double nativeValue = 579.1674954986305;
        var value = Fake.lognormal(14, 0, 250, new BigDecimal("1.25"));
        assertEquals(GbNumber.Kind.INEXACT, value.kind());
        assertEquals(nativeValue, value.doubleValue(), Math.ulp(nativeValue));
    }

    @Test
    void nativeInexactLognormalAndSeedOverflow() {
        var normal = Fake.lognormal(42, 7, 100, new BigDecimal("0.5"));
        assertEquals(GbNumber.Kind.INEXACT, normal.kind());
        assertEquals("107.23660033584237", normal.toString());
        assertEquals("107.24", Fake.amount(42, 7, "USD", 100, new BigDecimal("0.5")).toString());
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertEquals(74636, Fake.between(9007199254740993L, 1, 1, 1_000_000));
            assertEquals(74636, Fake.between(9007199254740992L, 0, 1, 1_000_000));
            var overflow = Fake.lognormal(9007199254740993L, 9007199254740993L,
                    GbNumber.parse("1.00000000000000001"), GbNumber.parse("0.99999999999999999"));
            assertEquals(GbNumber.Kind.INEXACT, overflow.kind());
            assertEquals("0.00321556770595131", overflow.toString());
        } finally {
            System.setErr(original);
        }
        String warning = "warning: this product of two exact integers does not fit a whole number the runtime can hold,"
                + " so the answer is approximate from here on at stdlib/fake.bas:29:";
        assertEquals(warning + "19 [2112]\n" + warning + "33 [2112]\n", stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void fakV01NativeSeedAndWeekendBoundary() {
        assertEquals("Nadia Kowal", Fake.person(2026, 0).get("name"));
        assertEquals("nadia.kowal@example.com", Fake.person(2026, 0).get("email"));
        assertEquals("Thistle Trading", Fake.company(2026, 0).get("name"));
        assertEquals("+1 555 0121", Fake.phone(2026, 0));
        assertEquals("433.62", Fake.amount(2026, 0, "USD", 1000, 1).toString());
        assertEquals(List.of(1, 5, 6), Fake.sample(2026, 10, 3));
        assertEquals(SATURDAY, Fake.dateBetween(2026, 0, SATURDAY, SATURDAY));
        assertEquals(FRIDAY, Fake.businessDate(2026, 0, SATURDAY, SATURDAY));
        assertEquals("fake.lognormal needs a positive median",
                assertThrows(GbError.class, () -> Fake.lognormal(2026, 0, 0, 1)).getMessage());
        assertThrows(GbError.class, () -> Fake.dateBetween(2026, 0, SATURDAY, FRIDAY));
        assertThrows(GbError.class, () -> Fake.pick(2026, 0, List.of()));
        assertThrows(GbError.class, () -> Fake.weighted(2026, 0, List.of("x"), List.of(0)));
    }

    @Test
    void fakV02InvoiceTotalsAndReferences() {
        var customers = Fake.customers(2026, 500);
        assertEquals(500, customers.stream().map(row -> row.get("email")).distinct().count());
        assertEquals(500, customers.stream().map(row -> row.get("name")).distinct().count());
        Set<Object> ids = customers.stream().map(row -> row.get("id")).collect(Collectors.toSet());
        var invoices = Fake.invoices(2026, customers, 3, FRIDAY, SATURDAY, "USD");
        assertEquals("INV0000", invoices.get(0).get("id"));
        for (var invoice : invoices) {
            assertEquals(FRIDAY, invoice.get("on_date"));
            assertTrue(ids.contains(invoice.get("customer")));
            Money total = Money.of("USD", "0");
            for (Object line : (List<?>) invoice.get("lines")) {
                total = total.add((Money) ((Map<?, ?>) line).get("amount"));
            }
            assertEquals(total, invoice.get("total"));
        }
        assertThrows(GbError.class, () -> Fake.invoices(2026, List.of(), 3, FRIDAY, SATURDAY, "USD"));
    }

    @Test
    void fakV03EachPlantPreservesTheOriginalRows() {
        Money total = Money.of("USD", "4317.82");
        var original = List.<Map<String, Object>>of(Map.of("id", "X0001", "on_date", FRIDAY, "total", total));
        var round = Fake.plant(original, spec("round_dollar"));
        assertEquals(Money.of("USD", "4000"), round.rows().get(0).get("total"));
        assertEquals(total, round.planted().get(0).get("was"));
        var under = Fake.plant(original, Map.of("anomaly", "just_under", "count", 1, "at", 2026, "threshold", 5000));
        Money newAmount = (Money) under.planted().get(0).get("now");
        assertTrue(newAmount.compareTo(Money.of("USD", "4750")) >= 0 && newAmount.compareTo(Money.of("USD", "5000")) < 0);
        var weekend = Fake.plant(original, spec("weekend"));
        var moved = (GbDateTime) weekend.planted().get(0).get("now");
        assertTrue(moved.value().getDayOfWeek().getValue() >= 6 && moved.compareTo(FRIDAY) > 0);
        var duplicated = Fake.plant(original, spec("duplicate"));
        assertEquals("X0002", duplicated.rows().get(1).get("id"));
        assertEquals("X0001", duplicated.planted().get(0).get("source"));
        assertEquals(total, duplicated.rows().get(1).get("total"));
        var gap = Fake.plant(original, spec("sequence_gap"));
        assertEquals(List.of(), gap.rows());
        assertEquals(UNKNOWN, gap.planted().get(0).get("index"));
        assertEquals(original.get(0), gap.planted().get(0).get("was"));
        assertEquals(total, original.get(0).get("total"));
        assertEquals(FRIDAY, original.get(0).get("on_date"));
        assertThrows(GbError.class, () -> Fake.plant(original, spec("just_under")));
        assertThrows(GbError.class, () -> Fake.plant(List.of(Map.of("id", "text")), spec("duplicate")));
        assertThrows(GbError.class, () -> Fake.plant(original, Map.of("anomaly", "weekend", "at", 2, "count", 1, "avoid", List.of(0))));
    }

    private static Map<String, Object> spec(String kind) {
        return Map.of("anomaly", kind, "count", 1, "at", 2026);
    }

    @Test
    void fakV04PortfolioDefaultsAndRefusals() {
        var rate = new BigDecimal("0.05");
        var rows = Fake.portfolio(2026, 1,
                Map.of("from", FRIDAY, "to", SATURDAY, "currency", "USD", "rate_low", rate, "rate_high", rate, "terms", List.of(12)));
        assertEquals("LN0000", rows.get(0).get("id"));
        assertEquals(FRIDAY, rows.get(0).get("opened"));
        assertEquals(12, rows.get(0).get("term"));
        assertEquals(rate, rows.get(0).get("rate"));
        assertEquals("fake.portfolio needs a currency", assertThrows(GbError.class,
                () -> Fake.portfolio(2026, 1, Map.of("from", FRIDAY, "to", SATURDAY))).getMessage());
        assertEquals("fake.portfolio: rate_high is below rate_low", assertThrows(GbError.class, () -> Fake.portfolio(2026, 1,
                Map.of("from", FRIDAY, "to", SATURDAY, "currency", "USD", "rate_low", 1, "rate_high", 0))).getMessage());
    }
}
