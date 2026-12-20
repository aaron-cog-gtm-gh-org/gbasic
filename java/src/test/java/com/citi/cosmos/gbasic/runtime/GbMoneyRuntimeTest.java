package com.citi.cosmos.gbasic.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class GbMoneyRuntimeTest {

    @Test
    void builtinCurrencyCountMatchesIsoTable() {
        MoneyRegistry reg = new MoneyRegistry();
        assertEquals(178, reg.currencies().size());
        reg.register("ITL", 0);
        assertEquals(179, reg.currencies().size());
    }

    @Test
    void authoredExcessPrecisionIsRejectedWhileComputedRounds() {
        MoneyRegistry reg = new MoneyRegistry();
        CurrencySpec usd = reg.get("USD");
        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> GbMoney.fromText(usd, "1.23456789"));
        assertEquals("USD: money text has more decimal places than the currency can store (USD stores 6)", ex.getMessage());

        GbMoney computed = GbMoney.fromComputed(usd, new BigDecimal("19.95").multiply(new BigDecimal("1.08")));
        assertEquals("21.55", computed.format());
    }

    @Test
    void guardDigitsPreserveDivisionAndDetectOverflow() {
        MoneyRegistry reg = new MoneyRegistry();
        CurrencySpec usd = reg.get("USD");
        GbMoney h = GbMoney.fromText(usd, "100.00");
        assertEquals("100.00", h.divide(3).multiply(3).format());

        GbMoney ceiling = GbMoney.fromText(usd, "9223372036854.77");
        GbMoney cent = GbMoney.fromText(usd, "0.01");
        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> ceiling.add(cent));
        assertEquals("money value is out of range", ex.getMessage());
    }

    @Test
    void allocationDistributesRemainderExactToMinorUnit() {
        MoneyRegistry reg = new MoneyRegistry();
        GbMoney bill = GbMoney.fromText(reg.get("USD"), "100.00");
        List<GbMoney> parts = MoneyAllocator.allocate(bill, 3);
        assertEquals("[33.34,33.33,33.33]", GbFormat.formatMoneyList(parts));
    }

    @Test
    void fxConversionUsesLatestEffectiveDateAndRefusesInversion() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(reg);
        fx.registerRate("USD", "EUR", "0.92", LocalDate.of(2026, 1, 1));
        fx.registerRate("USD", "EUR", "0.95", LocalDate.of(2026, 6, 1));

        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");
        assertEquals("920.00", fx.convert(u, "EUR", LocalDate.of(2026, 3, 1)).format());
        assertEquals("950.00", fx.convert(u, "EUR", LocalDate.of(2026, 12, 1)).format());
        assertEquals("1000.00", fx.convert(u, "USD", LocalDate.of(2026, 6, 1)).format());

        GbMoney e = GbMoney.fromText(reg.get("EUR"), "500.00");
        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> fx.convert(e, "USD", LocalDate.of(2026, 6, 1)));
        assertEquals(
                "no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread",
                ex.getMessage());
        assertFalse(u.sameValue(e));
        assertTrue(u.sameValue(GbMoney.fromLiteral(reg.get("USD"), new BigDecimal("1000.00"))));
    }
}
