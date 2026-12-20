package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.*;

class FundamentalsTest {
    @Test
    void unknownConceptDoesNotProduceAnEmptyNumericSeries() {
        assertEquals(UNKNOWN, Fundamentals.series(Map.of(), "not_a_concept"));
        assertEquals(UNKNOWN, Fundamentals.seriesAsFiled(Map.of(), "not_a_concept"));
    }

    private static final Fundamentals CALCULATOR = new Fundamentals(code -> fail("unexpected warning " + code));
    private static final String END = "2024-12-31";

    @Test
    void v01_sourceDerivedSeriesGoldenAndFallbacks() throws IOException {
        // stdlib/fundamentals.bas:24–244
        assertEquals(25, Fundamentals.concepts().size());
        assertEquals(List.of("revenue", "cost_of_revenue", "gross_profit"), Fundamentals.concepts().subList(0, 3));
        var latest = fact(END, "FY", "2025-03-01", "z", 125);
        var tie = fact(END, "FY", "2025-03-01", "z", 126);
        var smallerAccession = fact(END, "FY", "2025-03-01", "a", 115);
        var earlierFiling = fact(END, "FY", "2025-02-01", "zz", 100);
        var missingPeriod = fact("2023-12-31", "", "2024-02-01", "a", 50);
        missingPeriod.remove("fp");
        var rows = List.of(earlierFiling, smallerAccession, latest, tie, missingPeriod);
        var gaap = Map.of("Revenues", unit("USD", List.of(fact(END, "FY", "2025-03-01", "z", 999))),
                "GrossProfit", Map.of("units", Map.of("shares", List.of(latest), "USD", List.of())));
        var dei = Map.of("RevenueFromContractWithCustomerExcludingAssessedTax",
                Map.of("units", Map.of("shares", List.of(), "USD", rows)));
        var data = Map.of("facts", Map.of("us-gaap", gaap, "dei", dei));

        Path golden = Path.of(System.getProperty("gbasic.repo.root"), "java/src/test/resources/fundamentals-series.out");
        GoldenTestSupport.assertStdoutAgainst(golden, args -> {
            var best = frame(Fundamentals.series(data, "revenue"));
            var history = frame(Fundamentals.seriesAsFiled(data, "revenue"));
            for (String column : List.of("end", "start", "fp", "value", "accession")) {
                GbPrint.print(best.get(column));
            }
            GbPrint.print(history.get("value"));
        });
        assertSame(UNKNOWN, Fundamentals.series(data, "bad-concept"));
        assertSame(UNKNOWN, Fundamentals.seriesAsFiled(data, "net_income"));
        assertEquals(List.of(), frame(Fundamentals.series(data, "gross_profit")).get("value"));
        var units = new LinkedHashMap<String, Object>();
        units.put("EUR", List.of(earlierFiling));
        units.put("GBP", List.of(smallerAccession));
        var tag = "Revenues";
        assertEquals(List.of(100), frame(Fundamentals.series(input(Map.of(tag, Map.of("units", units))), "revenue"))
                .get("value"));
        units.put("shares", List.of(latest));
        assertEquals(List.of(125), frame(Fundamentals.series(input(Map.of(tag, Map.of("units", units))), "revenue"))
                .get("value"));
    }

    @Test
    void v02_derivedMetricFormulasAndDriverPeriods() {
        // stdlib/fundamentals.bas:255–484
        var facts = input(Map.ofEntries(
                metric("NetCashProvidedByUsedInOperatingActivities", 20),
                metric("PaymentsToAcquirePropertyPlantAndEquipment", 4),
                metric("LongTermDebtNoncurrent", 10),
                metric("CashAndCashEquivalentsAtCarryingValue", 2),
                metric("Revenues", 100), metric("GrossProfit", 50),
                metric("OperatingIncomeLoss", 10), metric("NetIncomeLoss", 8),
                metric("DepreciationAndAmortization", 6), metric("InterestExpense", 2),
                metric("AssetsCurrent", 9), metric("LiabilitiesCurrent", 3)));
        assertEquals(List.of("end", "fp", "fy", "value"), List.copyOf(CALCULATOR.fcf(facts).keySet()));
        assertCell(CALCULATOR.fcf(facts), "value", "16");
        var debt = CALCULATOR.debt(facts);
        assertCell(debt, "total", "10");
        assertSame(UNKNOWN, debt.get("current").get(0));
        assertCell(debt, "noncurrent", "10");
        assertCell(debt, "net", "8");
        var margins = CALCULATOR.margins(facts);
        assertCell(margins, "gross", "0.5");
        assertCell(margins, "operating", "0.1");
        assertCell(margins, "net", "0.08");
        var ratios = CALCULATOR.ratios(facts);
        assertCell(ratios, "interest_coverage", "5.0");
        assertCell(ratios, "current_ratio", "3.0");
        assertCell(ratios, "net_debt_ebitda", "0.5");
        assertCell(ratios, "fcf_conversion", "2.0");
    }

    @Test
    void v03_latestFiscalYearAndUnknownPropagation() {
        // stdlib/fundamentals.bas:255–331,487–555
        var revenue = unit("USD", List.of(fact("2023-12-31", "FY", "2024-02-01", "a", 3),
                fact(END, "FY", "2025-02-01", "b", 0), fact("2025-03-31", "Q1", "2025-04-01", "c", 100)));
        var input = input(Map.of("Revenues", revenue, "GrossProfit", metric("GrossProfit", 2).getValue(),
                "LongTermDebtNoncurrent", metric("LongTermDebtNoncurrent", 7).getValue(),
                "LongTermDebtCurrent", metric("LongTermDebtCurrent", 3).getValue()));
        assertCell(CALCULATOR.debt(input), "total", "10");
        assertSame(UNKNOWN, CALCULATOR.debt(input).get("net").get(0));
        assertEquals(List.of(UNKNOWN, UNKNOWN, UNKNOWN), CALCULATOR.margins(input).get("gross"));
        var result = CALCULATOR.compare(List.of(input, Map.of("entityName", "Test co")), List.of(
                "revenue", "revenue", "fcf", "net_debt", "gross_margin", "operating_margin", "net_margin", "current_ratio"));
        assertEquals(List.of("unknown", "Test co"), result.get("company"));
        assertEquals(List.of(0, 0, UNKNOWN, UNKNOWN), result.get("revenue"));
        for (String key : List.of("fcf", "net_debt", "gross_margin", "operating_margin", "net_margin", "current_ratio")) {
            assertEquals(List.of(UNKNOWN, UNKNOWN), result.get(key));
        }
    }

    private static void assertCell(Map<String, List<Object>> frame, String name, String expected) {
        Object cell = frame.get(name).get(0);
        assertEquals(GbNumber.Order.EQUAL, GbNumber.parse(expected).compare(
                cell instanceof GbNumber n ? n : GbNumber.parse(cell.toString())));
    }

    private static Map<String, Object> fact(String end, String fp, String filed, String accession, int value) {
        return new LinkedHashMap<>(Map.of("end", end, "fp", fp, "filed", filed, "accn", accession,
                "val", value, "fy", 2024, "form", "10-K"));
    }

    private static Map.Entry<String, Object> metric(String tag, int value) {
        return Map.entry(tag, unit("USD", List.of(fact(END, "FY", "2025-02-01", "a", value))));
    }

    private static Map<String, Object> unit(String unit, List<?> values) {
        return Map.of("units", Map.of(unit, values));
    }

    private static Map<String, Object> input(Map<String, ?> gaap) {
        return Map.of("facts", Map.of("us-gaap", gaap));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<Object>> frame(Object value) {
        return (Map<String, List<Object>>) value;
    }
}
