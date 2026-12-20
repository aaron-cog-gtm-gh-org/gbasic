package org.gbasic.migration.examples.money_cookbook;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyCurrencies;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class MoneyCookbookNumbersParityTest {
    @Test
    void constructionV01() throws Exception {
        assertStdout("examples/money_cookbook/01_exact_by_construction.bas", Example01ExactByConstruction::main);
    }

    @Test
    void constructionV02() {
        // examples/money_cookbook/01_exact_by_construction.bas:19–59
        assertEquals("0.00", Example01ExactByConstruction.addCents(0).toString());
        assertEquals("0.01", Example01ExactByConstruction.addCents(1).toString());
        assertEquals("10.000000", Example01ExactByConstruction.addCents(1000).text());
        assertEquals("1.234567", Money.of("USD", "1.234567").text());
        assertEquals("USD: money text has more decimal places than the currency can store (USD stores 6)",
                assertThrows(ArithmeticException.class, () -> Money.of("USD", "1.23456789")).getMessage());
        Money fuel = Money.of("USD", "3.459");
        assertEquals("3.46", fuel.toString());
        assertEquals("34.59", fuel.multiply(GbNumber.integer(10)).toString());
    }

    @Test
    void currenciesV01() throws Exception {
        assertStdout("examples/money_cookbook/02_currencies.bas", Example02Currencies::main);
    }

    @Test
    void currenciesV02() {
        // examples/money_cookbook/02_currencies.bas:7–44; src/eval.c:39713–39782
        MoneyCurrencies catalog = new MoneyCurrencies();
        Money usd = Money.of(catalog.unit("USD"), "19.95");
        Money eur = Money.of(catalog.unit("EUR"), "19.95");
        assertEquals("39.90", usd.add(usd).toString());
        assertEquals(0, usd.compareTo(usd));
        assertNotEquals(usd, eur);
        assertThrows(IllegalArgumentException.class, () -> usd.add(eur));
        assertThrows(IllegalArgumentException.class, () -> usd.compareTo(eur));
        assertThrows(IllegalArgumentException.class, () -> catalog.unit("ITL"));
        assertEquals(178, catalog.count());
        catalog.register("ITL", 0);
        assertEquals(179, catalog.count());
        assertEquals("1000", Money.of(catalog.unit("ITL"), "1000").toString());
        catalog.register("ITL", 1);
        assertEquals(179, catalog.count());
        assertEquals(1, catalog.unit("ITL").minorDigits());
        assertEquals(178, new MoneyCurrencies().count());
    }

    @Test
    void arithmeticV01() throws Exception {
        assertStdout("examples/money_cookbook/03_arithmetic_keeps_the_cents.bas",
                Example03ArithmeticKeepsTheCents::main);
    }

    @Test
    void arithmeticV02() {
        // examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:15–46
        GbNumber three = GbNumber.integer(3);
        Money thirdCent = Money.of("USD", "0.01").divide(three);
        assertEquals("0.003333", thirdCent.text());
        assertEquals("0.00", thirdCent.toString());
        assertEquals("0.01", thirdCent.multiply(three).toString());
        assertEquals("0.333333", Money.of("USD", "1.00").divide(three).text());
        Money micro = Money.of("USD", "0.000001");
        Money max = Money.of("USD", "9223372036854.775806").add(micro);
        assertEquals("9223372036854.775807", max.text());
        assertEquals("money value is out of range",
                assertThrows(ArithmeticException.class, () -> max.add(micro)).getMessage());
    }
}
