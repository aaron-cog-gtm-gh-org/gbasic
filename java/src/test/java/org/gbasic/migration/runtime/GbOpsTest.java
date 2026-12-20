package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.DIVIDE;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.LT;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GbOpsTest {
    private static final String SOURCE = "stdlib/lending.bas";
    private static final GbOps.Site INDEX = new GbOps.Site(SOURCE, 253, 21);
    private static final GbOps.Site CONDITION = new GbOps.Site(SOURCE, 222, 9);
    private static final GbOps.Site COMPARE = new GbOps.Site(SOURCE, 222, 14);
    private static final GbOps.Site ADDITION = new GbOps.Site(SOURCE, 258, 47);
    private static final Money ZERO_USD = Money.of("USD", "0");

    @Test
    void recordIndexDistinguishesAbsentAndExplicitNothing() {
        var fields = Map.of("nothing", NOTHING, "unknown", UNKNOWN);
        assertSame(UNKNOWN, GbOps.index(fields, "absent", INDEX));
        assertSame(UNKNOWN, GbOps.index(fields, "unknown", INDEX));
        assertSame(NOTHING, GbOps.index(fields, "nothing", INDEX));
    }

    @Test
    void unknownComparisonRefusesAtTheConditionSite() {
        assertEquals(false, GbOps.condition(NOTHING, CONDITION));
        Object comparison = GbOps.compare(LT, ZERO_USD, UNKNOWN, COMPARE);
        assertSame(UNKNOWN, comparison);
        var error = assertThrows(GbRuntimeException.class,
                () -> GbOps.condition(comparison, CONDITION));
        assertDiagnostic(error, 222, 9, "unknown cannot be used as a condition");
    }

    @Test
    void moneyAdditionPreservesUnknownUnlessTextConcatenates() {
        Money fee = Money.of("USD", "25.00");
        assertEquals(fee, GbOps.arithmetic(ADD, ZERO_USD, fee, ADDITION));
        assertSame(UNKNOWN, GbOps.arithmetic(ADD, ZERO_USD, UNKNOWN, ADDITION));
        assertSame(UNKNOWN, GbOps.arithmetic(ADD, UNKNOWN, NOTHING, ADDITION));
        assertEquals("0.001", GbOps.arithmetic(ADD, ZERO_USD, "1", ADDITION));
        assertEquals("unknown1", GbOps.arithmetic(ADD, UNKNOWN, "1", ADDITION));
        assertEquals("1nothing", GbOps.arithmetic(ADD, "1", NOTHING, ADDITION));
    }

    @Test
    void moneyAdditionDistinguishesNothingFromPlainNumbers() {
        var nothing = assertThrows(GbRuntimeException.class,
                () -> GbOps.arithmetic(ADD, ZERO_USD, NOTHING, ADDITION));
        assertDiagnostic(nothing, 258, 47, "cannot use '+' between money and nothing");
        var number = assertThrows(GbRuntimeException.class,
                () -> GbOps.arithmetic(ADD, Money.of("EUR", "0"), GbNumber.integer(1), ADDITION));
        assertDiagnostic(number, 258, 47,
                "cannot use '+' between money and a plain number; money needs a currency -- write {EUR}\"0.00\" rather than 0");
    }

    private static void assertDiagnostic(GbRuntimeException error, int line, int column, String message) {
        assertDiagnostic(error, new GbOps.Site(SOURCE, line, column), message);
    }

    private static void assertDiagnostic(GbRuntimeException error, GbOps.Site site, String message) {
        assertEquals(1003, error.code());
        assertEquals(site.source(), error.source());
        assertEquals(site.line(), error.line());
        assertEquals(site.column(), error.column());
        assertEquals(message, error.getMessage());
    }

    @Test
    void siteOperationsMatchNativeDisagreementProbes() {
        Money eur = Money.of("EUR", "1.00");
        Money usd = Money.of("USD", "1.00");
        GbNumber one = GbNumber.integer(1);
        var textSite = new GbOps.Site("unknown-text.gbas", 2, 17);
        var indexSite = new GbOps.Site("array-index.gbas", 2, 12);
        var addSite = new GbOps.Site("eur-plus-number.gbas", 2, 23);
        var equalitySite = new GbOps.Site("currency-equality.gbas", 2, 23);
        var divideSite = new GbOps.Site("number-over-eur.gbas", 2, 12);
        assertEquals("unknown1", GbOps.arithmetic(ADD, UNKNOWN, "1", textSite));
        assertDiagnostic(assertThrows(GbRuntimeException.class, () -> GbOps.index(List.of(one), "id", indexSite)),
                indexSite, "indexing an array expected number but got string");
        assertDiagnostic(assertThrows(GbRuntimeException.class, () -> GbOps.arithmetic(ADD, eur, one, addSite)),
                addSite, "cannot use '+' between money and a plain number; money needs a currency -- write {EUR}\"0.00\" rather than 0");
        assertEquals(false, GbOps.compare(EQ, eur, usd, equalitySite));
        assertDiagnostic(assertThrows(GbRuntimeException.class,
                        () -> GbOps.arithmetic(DIVIDE, GbNumber.integer(12), eur, divideSite)),
                divideSite, "cannot use '/' between money and a plain number; money needs a currency -- write {EUR}\"0.00\" rather than 0");
    }

    @Test
    void floorPreservesExactValuesAndReturnsWholeBinary64AsExactOnlyThroughTwoToThe53rd() {
        GbNumber exact = GbOps.floor(GbNumber.parse("0.99999999999999999"), ADDITION);
        assertEquals(GbNumber.Kind.INTEGER, exact.kind());
        assertEquals("0", exact.toString());
        assertEquals(GbNumber.Kind.INTEGER, GbOps.floor(GbNumber.inexact(0x1p53), ADDITION).kind());
        assertEquals(GbNumber.Kind.INEXACT, GbOps.floor(GbNumber.inexact(Math.nextUp(0x1p53)), ADDITION).kind());
    }
}
