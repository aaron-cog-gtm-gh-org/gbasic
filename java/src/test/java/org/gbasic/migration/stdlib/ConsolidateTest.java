package org.gbasic.migration.stdlib;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ConsolidateTest {
    @Test
    void parsesNativeNumberAndMoneyFormsWithoutRounding() {
        assertEquals("rate12", Consolidate.normalizeName(" Rate 12 (%) "));
        GbNumber exact = GbNumber.parse("0.100000000000000001");
        assertSame(exact, Consolidate.toMoney(exact));
        assertEquals(exact.exactValue(), ((GbNumber) Consolidate.toMoney("$0.100000000000000001")).exactValue());
        for (String text : List.of("($1,200.00)", "1,200.00-", "-1,200.00", "(-1,200.00-)")) {
            assertEquals("-1200", GbPrint.format(Consolidate.toMoney(text)));
        }
        assertEquals("123.45", GbPrint.format(Consolidate.toNumber("  1 2 3.45\t")));
        assertEquals("text", Consolidate.toText(" \ttext\n"));
        assertSame(UNKNOWN, Consolidate.toText(UNKNOWN));
        for (String text : List.of("", "+1", ".5", "1e2", "1.")) {
            assertSame(UNKNOWN, Consolidate.toMoney(text));
            assertSame(UNKNOWN, Consolidate.toNumber(text));
        }
    }

    @Test
    void choosesPercentScalePerColumnAndHonorsExplicitSign() {
        assertEquals("0.0525", GbPrint.format(Consolidate.toPercent("5.25%", "fraction")));
        assertEquals("0.0525", GbPrint.format(Consolidate.toPercent("5.25", "whole")));
        assertEquals("5.25", GbPrint.format(Consolidate.toPercent("5.25", "infer")));
        assertEquals("0.01", GbPrint.format(Consolidate.toPercent(num(1), "whole")));
        assertSame(UNKNOWN, Consolidate.toPercent("TBD%", "fraction"));
        assertSame(UNKNOWN, Consolidate.toPercent(true, "whole"));
        assertEquals("no numeric values to judge", Consolidate.inferPercentScale(List.of("N/A%", UNKNOWN)).get("why"));
        assertEquals("the values carry a written % sign",
                Consolidate.inferPercentScale(List.of("N/A%", num(2))).get("why"));
        assertEquals("a value exceeds 1, which no fraction rate can",
                Consolidate.inferPercentScale(List.of(num(-2))).get("why"));
        assertEquals(false, Consolidate.inferPercentScale(List.of("0.35", num(1))).get("certain"));
    }

    @Test
    void g21RefusesOnlyUnreadableNonblankCells() {
        var a = Frame.fromRows(List.of(record("Loan", "L1", "Bal $", "1,500.00", "Rate", "5.25", "Term", "36"),
                record("Loan", "L2", "Bal $", "TBD", "Rate", "n/a", "Term", "sixty"),
                record("Loan", "L3", "Bal $", "", "Rate", "4.75", "Term", "48"),
                record("Loan", "L4", "Bal $", UNKNOWN, "Rate", "  ", "Term", UNKNOWN)));
        var result = Consolidate.merge(List.of(record("name", "A", "frame", a)),
                record("columns", record("loan", record("from", List.of("Loan"), "kind", "text", "required", true),
                        "balance", record("from", List.of("Bal"), "kind", "money", "required", true),
                        "rate", record("kind", "percent", "scale", "whole"), "term", record("kind", "number"),
                        "notes", record("kind", "text"))));
        assertEquals(true, result.get("ok"));
        assertEquals(Map.of("A", Map.of("loan", "Loan", "balance", "Bal $", "rate", "Rate", "term", "Term")),
                result.get("mapping"));
        assertEquals(GbPrint.format(List.of(refusal("Bal $", "balance", "TBD", "not money"),
                refusal("Rate", "rate", "n/a", "not a percent"), refusal("Term", "term", "sixty", "not a number"))),
                GbPrint.format(result.get("refused")));
        var rows = ((Frame) result.get("frame")).toRows();
        assertEquals("1500", GbPrint.format(rows.get(0).get("balance")));
        assertSame(UNKNOWN, rows.get(0).get("notes"));
        assertSame(UNKNOWN, rows.get(1).get("balance"));
        assertSame(UNKNOWN, rows.get(2).get("balance"));
        assertEquals(List.of("A.rate: scale declared as whole",
                "A: 3 value(s) could not be read and are unknown: see refused"), result.get("notes"));
    }

    @Test
    void g21AmbiguityPrecedesMissingAndExactNamesResolve() {
        var two = source("D", record("Parts", num(12), "Parts $", GbNumber.parse("15.5"), "Tech", "Ana"));
        var one = source("P", record("Parts", num(12), "Tech", "Ana", "Rate", "0.4"));
        var result = Consolidate.merge(List.of(two, one), record("source_column", "origin", "columns",
                record("parts", record("names", List.of("Parts $"), "kind", "number"),
                        "technician", record("from", List.of("Tech"), "kind", "text", "required", true),
                        "rate", record("kind", "percent"))));
        assertEquals(false, result.get("ok"));
        assertEquals(List.of("D"), result.get("rejected"));
        assertEquals(List.of("P"), result.get("accepted"));
        assertEquals(Map.of("D", Map.of("technician", "Tech"),
                "P", Map.of("parts", "Parts", "technician", "Tech", "rate", "Rate")), result.get("mapping"));
        assertEquals(List.of("D: REJECTED, two columns match one rule: parts (Parts, Parts $) -- name one in `from` with `exact: true`",
                "P.rate: AMBIGUOUS, assumed fraction (every value is at or below 1: fractions, or whole percents under 1% -- declare `scale` to be sure)"),
                result.get("notes"));
        assertEquals("P", ((Frame) result.get("frame")).toRows().get(0).get("origin"));
        var exact = Consolidate.merge(List.of(one, two), record("columns",
                record("Parts", record("from", List.of("Parts $"), "kind", "number", "exact", true, "required", true),
                        "Tech", record("exact", true, "kind", "text"))));
        assertEquals(List.of("P: REJECTED, missing required column(s) Parts"), exact.get("notes"));
        assertEquals("15.5", GbPrint.format(((Frame) exact.get("frame")).toRows().get(0).get("Parts")));
        assertEquals("Parts", Consolidate.findColumn(List.of("Parts", "Parts $"), "other", List.of("Parts $", "Other")));
    }

    private static Map<String, Object> source(String name, Map<String, Object> row) {
        return record("name", name, "frame", Frame.fromRows(List.of(row)));
    }

    private static Map<String, Object> refusal(String column, String canonical, String value, String why) {
        return record("source", "A", "row", num(1), "column", column, "canon", canonical, "value", value, "why", why);
    }
}
