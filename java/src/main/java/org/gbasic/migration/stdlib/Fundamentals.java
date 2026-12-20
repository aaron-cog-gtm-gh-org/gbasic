package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Fundamentals {
    private static final Map<String, List<String>> CONCEPTS = conceptMap();
    private static final List<String> SERIES_COLUMNS = List.of("end", "start", "value", "fy", "fp", "form",
            "accession", "filed");
    private static final GbNumber ZERO = GbNumber.integer(0);
    private final IntConsumer warnings;

    public Fundamentals() {
        this(code -> System.err.println("warning [" + code + "]: exact arithmetic became inexact"));
    }

    public Fundamentals(IntConsumer warnings) {
        this.warnings = warnings;
    }

    private static Map<String, List<String>> conceptMap() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        map.put("revenue", List.of("RevenueFromContractWithCustomerExcludingAssessedTax", "Revenues", "SalesRevenueNet"));
        map.put("cost_of_revenue", List.of("CostOfGoodsAndServicesSold", "CostOfRevenue", "CostOfGoodsSold"));
        map.put("gross_profit", List.of("GrossProfit"));
        map.put("sga", List.of("SellingGeneralAndAdministrativeExpense", "GeneralAndAdministrativeExpense"));
        map.put("dep_amort", List.of("DepreciationDepletionAndAmortization", "DepreciationAmortizationAndAccretionNet", "DepreciationAndAmortization", "Depreciation"));
        map.put("operating_income", List.of("OperatingIncomeLoss"));
        map.put("net_income", List.of("NetIncomeLoss", "ProfitLoss"));
        map.put("interest_expense", List.of("InterestExpense", "InterestExpenseNonoperating", "InterestAndDebtExpense"));
        map.put("operating_cash_flow", List.of("NetCashProvidedByUsedInOperatingActivities", "NetCashProvidedByUsedInOperatingActivitiesContinuingOperations"));
        map.put("capex", List.of("PaymentsToAcquirePropertyPlantAndEquipment", "PaymentsToAcquireProductiveAssets"));
        map.put("cash", List.of("CashAndCashEquivalentsAtCarryingValue", "CashCashEquivalentsRestrictedCashAndRestrictedCashEquivalents"));
        map.put("receivables", List.of("AccountsReceivableNetCurrent", "ReceivablesNetCurrent"));
        map.put("current_assets", List.of("AssetsCurrent"));
        map.put("current_liabilities", List.of("LiabilitiesCurrent"));
        map.put("ppe_net", List.of("PropertyPlantAndEquipmentNet"));
        map.put("total_assets", List.of("Assets"));
        map.put("total_liabilities", List.of("Liabilities"));
        map.put("long_term_debt", List.of("LongTermDebtNoncurrent", "LongTermDebt"));
        map.put("long_term_debt_current", List.of("LongTermDebtCurrent", "DebtCurrent"));
        map.put("retained_earnings", List.of("RetainedEarningsAccumulatedDeficit"));
        map.put("book_equity", List.of("StockholdersEquity", "StockholdersEquityIncludingPortionAttributableToNoncontrollingInterest"));
        map.put("shares_outstanding", List.of("CommonStockSharesOutstanding", "EntityCommonStockSharesOutstanding", "WeightedAverageNumberOfDilutedSharesOutstanding"));
        map.put("share_based_comp", List.of("ShareBasedCompensation"));
        map.put("stock_repurchased", List.of("PaymentsForRepurchaseOfCommonStock"));
        map.put("dividends_paid", List.of("PaymentsOfDividendsCommon", "PaymentsOfDividends"));
        return Collections.unmodifiableMap(map);
    }

    public static List<String> concepts() {
        return List.copyOf(CONCEPTS.keySet());
    }

    private static Object field(Map<?, ?> record, String key) {
        return record.containsKey(key) ? record.get(key) : UNKNOWN;
    }

    private static Map<?, ?> record(Object value) {
        return value == UNKNOWN ? Map.of() : (Map<?, ?>) value;
    }

    private static Object findTag(Map<String, ?> facts, List<String> chain) {
        Map<?, ?> taxonomies = record(field(facts, "facts"));
        Map<?, ?> gaap = record(field(taxonomies, "us-gaap"));
        Map<?, ?> dei = record(field(taxonomies, "dei"));
        for (String tag : chain) {
            if (gaap.containsKey(tag)) {
                return gaap.get(tag);
            }
            if (dei.containsKey(tag)) {
                return dei.get(tag);
            }
        }
        return UNKNOWN;
    }

    private static List<?> selectUnit(Map<?, ?> node) {
        Map<?, ?> units = record(field(node, "units"));
        if (units.containsKey("USD")) {
            return (List<?>) units.get("USD");
        }
        if (units.containsKey("shares")) {
            return (List<?>) units.get("shares");
        }
        if (units.isEmpty()) {
            throw new IllegalArgumentException("companyfacts tag has no units");
        }
        return (List<?>) units.values().iterator().next();
    }

    private record Row(Object end, Object start, Object value, Object fy, Object fp, Object form,
                       Object accession, Object filed) {
        List<Object> values() {
            return List.of(end, start, value, fy, fp, form, accession, filed);
        }
    }

    private record FilingKey(Object start, Object end, Object fp) {}

    public static Object series(Map<String, ?> facts, String concept) {
        return factSeries(facts, concept, true);
    }

    public static Object seriesAsFiled(Map<String, ?> facts, String concept) {
        return factSeries(facts, concept, false);
    }

    private static Object factSeries(Map<String, ?> facts, String concept, boolean dedup) {
        var chain = CONCEPTS.get(concept);
        if (chain == null) {
            return UNKNOWN;
        }
        Object tag = findTag(facts, chain);
        if (tag == UNKNOWN) {
            return UNKNOWN;
        }
        List<Row> rows = new ArrayList<>();
        for (Object item : selectUnit(record(tag))) {
            Map<?, ?> fact = record(item);
            rows.add(new Row(field(fact, "end"), fact.containsKey("start") ? fact.get("start") : "",
                    field(fact, "val"), field(fact, "fy"), fact.containsKey("fp") ? fact.get("fp") : "",
                    field(fact, "form"), field(fact, "accn"), field(fact, "filed")));
        }
        if (dedup) {
            Map<FilingKey, Row> best = new LinkedHashMap<>();
            for (Row row : rows) {
                FilingKey key = new FilingKey(row.start, row.end, row.fp);
                Row older = best.get(key);
                if (older == null || later(row, older)) {
                    best.put(key, row);
                }
            }
            rows = new ArrayList<>(best.values());
        }
        rows.sort(Comparator.comparing((Row r) -> GbPrint.format(r.end)).thenComparing(r -> GbPrint.format(r.start)));
        Map<String, List<Object>> frame = emptyFrame(SERIES_COLUMNS);
        for (Row row : rows) {
            append(frame, row.values());
        }
        return freeze(frame);
    }

    private static boolean later(Row a, Row b) {
        if (!a.filed.equals(b.filed)) {
            return (a.filed instanceof String x && b.filed instanceof String y) && x.compareTo(y) > 0;
        }
        return (a.accession instanceof String x && b.accession instanceof String y) && x.compareTo(y) > 0;
    }

    private static Map<String, List<Object>> emptyFrame(List<String> columns) {
        Map<String, List<Object>> frame = new LinkedHashMap<>();
        for (String column : columns) {
            frame.put(column, new ArrayList<>());
        }
        return frame;
    }

    private static void append(Map<String, List<Object>> frame, List<Object> values) {
        int i = 0;
        for (List<Object> column : frame.values()) {
            column.add(values.get(i++));
        }
    }

    private static Map<String, List<Object>> freeze(Map<String, List<Object>> frame) {
        frame.replaceAll((name, column) -> List.copyOf(column));
        return Collections.unmodifiableMap(frame);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<Object>> asFrame(Object series) {
        return (Map<String, List<Object>>) series;
    }

    private record Period(Object end, Object fp, Object fy) {
        String key() {
            return GbPrint.format(end) + "|" + GbPrint.format(fp);
        }
    }

    private static List<Period> periods(Object series) {
        if (series == UNKNOWN) {
            return List.of();
        }
        Map<String, List<Object>> frame = asFrame(series);
        List<Period> out = new ArrayList<>();
        for (int i = 0; i < frame.get("end").size(); i++) {
            out.add(new Period(frame.get("end").get(i), frame.get("fp").get(i), frame.get("fy").get(i)));
        }
        return out;
    }

    private static Map<String, Object> index(Object series, String column) {
        Map<String, Object> idx = new LinkedHashMap<>();
        List<Period> ps = periods(series);
        for (int i = 0; i < ps.size(); i++) {
            idx.put(ps.get(i).key(), asFrame(series).get(column).get(i));
        }
        return idx;
    }

    private static Object at(Map<String, Object> index, String key) {
        return index.getOrDefault(key, UNKNOWN);
    }

    private static Map<String, Object> metric(Map<String, ?> facts, String concept) {
        return index(series(facts, concept), "value");
    }

    private static GbNumber number(Object value) {
        return value instanceof GbNumber n ? n : GbNumber.parse(((Number) value).toString());
    }

    private Object arithmetic(GbNumber.Operator operator, Object a, Object b) {
        return a == UNKNOWN || b == UNKNOWN ? UNKNOWN : number(a).calculate(operator, number(b), warnings);
    }

    private static Object divide(Object a, Object b) {
        return a == UNKNOWN || b == UNKNOWN || number(b).compare(ZERO) == GbNumber.Order.EQUAL
                ? UNKNOWN : number(a).divide(number(b));
    }

    private static Map<String, List<Object>> derive(Object driver, List<String> columns,
                                                    Function<String, List<Object>> compute) {
        List<String> names = new ArrayList<>(List.of("end", "fp", "fy"));
        names.addAll(columns);
        var out = emptyFrame(names);
        for (Period period : periods(driver)) {
            List<Object> row = new ArrayList<>(List.of(period.end, period.fp, period.fy));
            row.addAll(compute.apply(period.key()));
            append(out, row);
        }
        return freeze(out);
    }

    public Map<String, List<Object>> fcf(Map<String, ?> facts) {
        Object ocf = series(facts, "operating_cash_flow");
        var oi = index(ocf, "value");
        var cap = metric(facts, "capex");
        return derive(ocf, List.of("value"), k -> List.of(
                arithmetic(GbNumber.Operator.SUBTRACT, at(oi, k), at(cap, k))));
    }

    public Map<String, List<Object>> debt(Map<String, ?> facts) {
        Object debt = series(facts, "long_term_debt");
        var noncurrent = index(debt, "value");
        var current = metric(facts, "long_term_debt_current");
        var cash = metric(facts, "cash");
        return derive(debt, List.of("total", "current", "noncurrent", "net"), k -> {
            Object nc = at(noncurrent, k);
            Object cur = at(current, k);
            Object total = arithmetic(GbNumber.Operator.ADD, nc, cur == UNKNOWN ? ZERO : cur);
            return List.of(total, cur, nc, arithmetic(GbNumber.Operator.SUBTRACT, total, at(cash, k)));
        });
    }

    public Map<String, List<Object>> margins(Map<String, ?> facts) {
        Object revenue = series(facts, "revenue");
        var rev = index(revenue, "value");
        var gp = metric(facts, "gross_profit");
        var oi = metric(facts, "operating_income");
        var ni = metric(facts, "net_income");
        return derive(revenue, List.of("gross", "operating", "net"), k ->
                List.of(divide(at(gp, k), at(rev, k)), divide(at(oi, k), at(rev, k)), divide(at(ni, k), at(rev, k))));
    }

    public Map<String, List<Object>> ratios(Map<String, ?> facts) {
        Object ni = series(facts, "net_income");
        var nii = index(ni, "value");
        var oi = metric(facts, "operating_income");
        var ie = metric(facts, "interest_expense");
        var ca = metric(facts, "current_assets");
        var cl = metric(facts, "current_liabilities");
        var da = metric(facts, "dep_amort");
        var net = index(debt(facts), "net");
        var freeCash = index(fcf(facts), "value");
        return derive(ni, List.of("interest_coverage", "current_ratio", "net_debt_ebitda", "fcf_conversion"), k -> {
            Object ebitda = arithmetic(GbNumber.Operator.ADD, at(oi, k), at(da, k));
            return List.of(divide(at(oi, k), at(ie, k)), divide(at(ca, k), at(cl, k)),
                    divide(at(net, k), ebitda), divide(at(freeCash, k), at(nii, k)));
        });
    }

    private static Object latestFY(Object frame, String column) {
        String end = "";
        Object latest = UNKNOWN;
        List<Period> ps = periods(frame);
        for (int i = 0; i < ps.size(); i++) {
            Period p = ps.get(i);
            if ("FY".equals(p.fp) && p.end instanceof String s && s.compareTo(end) > 0) {
                end = s;
                latest = asFrame(frame).get(column).get(i);
            }
        }
        return latest;
    }

    private Object latestMetric(Map<String, ?> facts, String key) {
        return switch (key) {
            case "fcf" -> latestFY(fcf(facts), "value");
            case "net_debt" -> latestFY(debt(facts), "net");
            case "gross_margin" -> latestFY(margins(facts), "gross");
            case "operating_margin" -> latestFY(margins(facts), "operating");
            case "net_margin" -> latestFY(margins(facts), "net");
            case "current_ratio" -> latestFY(ratios(facts), "current_ratio");
            default -> latestFY(series(facts, key), "value");
        };
    }

    public Map<String, List<Object>> compare(List<? extends Map<String, ?>> factsList, List<String> metrics) {
        List<String> keys = new ArrayList<>(List.of("company"));
        keys.addAll(metrics);
        var out = emptyFrame(keys);
        for (Map<String, ?> facts : factsList) {
            out.get("company").add(facts.containsKey("entityName") ? facts.get("entityName") : "unknown");
            for (String key : metrics) {
                out.get(key).add(latestMetric(facts, key));
            }
        }
        return freeze(out);
    }
}
