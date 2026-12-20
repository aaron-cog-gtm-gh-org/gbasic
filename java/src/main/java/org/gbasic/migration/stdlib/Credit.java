package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.DIVIDE;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.MULTIPLY;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.GE;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.LT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbOps.Comparison;
import org.gbasic.migration.runtime.GbOps.Site;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

/**
 * Port of {@code stdlib/credit.bas} — portfolio credit analytics: delinquency bucketing,
 * status-table validation, migration matrices, roll rates, vintage curves, charge-offs/recoveries,
 * and the {@code lending} bridge ({@code observe}).
 */
public final class Credit {
    private static final String SOURCE = "stdlib/credit.bas";
    private static final List<String> METHODS = List.of("mba", "ots");
    private static final List<String> BUCKETS = List.of(
            "current", "dpd_30", "dpd_60", "dpd_90", "dpd_120_plus", "paid_off", "charged_off");
    private static final List<String> ABSORBING = List.of("paid_off", "charged_off");
    private static final List<String> REQUIRED_ROW_FIELDS = List.of("id", "opened", "as_of", "status");
    private static final List<String> DEFAULT_BAD = List.of("dpd_90", "dpd_120_plus", "charged_off");

    private Credit() {}

    private static Site site(int line, int col) {
        return new Site(SOURCE, line, col);
    }

    private static boolean isUnknown(Object v) {
        return v == null || v == UNKNOWN;
    }

    private static boolean condCmp(Comparison op, Object l, Object r, int line, int condCol, int cmpCol) {
        return GbOps.condition(GbOps.compare(op, l, r, site(line, cmpCol)), site(line, condCol));
    }

    private static Object dot(Object obj, String key, int line, int accessCol, int fieldCol) {
        return GbOps.field(obj, key, site(line, fieldCol), site(line, accessCol));
    }

    private static Object idx(Object container, Object key, int line, int col) {
        return GbOps.index(container, key, site(line, col));
    }

    private static Object recGet(Map<?, ?> map, String key) {
        Object v = map.get(key);
        return v == null ? UNKNOWN : v;
    }

    public static List<String> methods() {
        return new ArrayList<>(METHODS);
    }

    public static List<String> buckets() {
        return new ArrayList<>(BUCKETS);
    }

    public static List<String> absorbing() {
        return new ArrayList<>(ABSORBING);
    }

    private static boolean isAbsorbing(Object b) {
        return b instanceof String s && ABSORBING.contains(s);
    }

    public static String bucket(Object unpaidObj, Object asOfObj, Object methodObj) {
        if (!(methodObj instanceof String method) || !METHODS.contains(method)) {
            throw err(79, 13,
                    "credit.bucket: method must be \"mba\" or \"ots\" -- they are a"
                            + " month apart and neither is the default (got " + GbPrint.format(methodObj) + ")");
        }
        if (!(unpaidObj instanceof List<?> unpaid)) {
            throw err(83, 13, "credit.bucket expects an array of unpaid due dates");
        }
        long due = 0;
        Object oldest = null;
        for (Object item : unpaid) {
            if (condCmp(LE, item, asOfObj, 88, 13, 18)) {
                due++;
                if (oldest == null || condCmp(LT, item, oldest, 91, 21, 26)) {
                    oldest = item;
                }
            }
        }
        if (due == 0) {
            return "current";
        }
        if ("mba".equals(method)) {
            return ladder(GbNumber.integer(due * 30L));
        }
        return ladder(Dates.between(oldest, asOfObj, "days"));
    }

    private static String ladder(GbNumber days) {
        if (days.compare(GbNumber.integer(120)) != GbNumber.Order.LESS) {
            return "dpd_120_plus";
        }
        if (days.compare(GbNumber.integer(90)) != GbNumber.Order.LESS) {
            return "dpd_90";
        }
        if (days.compare(GbNumber.integer(60)) != GbNumber.Order.LESS) {
            return "dpd_60";
        }
        if (days.compare(GbNumber.integer(30)) != GbNumber.Order.LESS) {
            return "dpd_30";
        }
        return "current";
    }

    public static GbNumber check(Object tableObj) {
        if (!(tableObj instanceof List<?> table)) {
            throw err(123, 13, "credit: the status table must be an array of rows");
        }
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (int i = 0; i < table.size(); i++) {
            Object rowObj = table.get(i);
            if (!(rowObj instanceof Map<?, ?> row)) {
                throw err(129, 17, "credit: row " + (i + 1) + " is not a record");
            }
            for (String field : REQUIRED_ROW_FIELDS) {
                if (isUnknown(recGet(row, field))) {
                    throw err(133, 21, "credit: row " + (i + 1) + " has no " + field);
                }
            }
            Object status = recGet(row, "status");
            if (!(status instanceof String s) || !BUCKETS.contains(s)) {
                throw err(137, 17,
                        "credit: row " + (i + 1) + " has status " + GbPrint.format(status)
                                + ", which is not a bucket (" + String.join(", ", BUCKETS) + ")");
            }
            String k = GbPrint.format(row.get("id")) + "@" + GbPrint.format(row.get("as_of"));
            if (seen.containsKey(k)) {
                throw err(143, 17,
                        "credit: loan " + GbPrint.format(row.get("id")) + " appears twice on "
                                + GbPrint.format(row.get("as_of"))
                                + " -- the migration count would be right and the population double");
            }
            seen.put(k, Boolean.TRUE);
        }
        return GbNumber.integer(table.size());
    }

    public static Map<String, Object> migration(Object tableObj, Object fromDateObj, Object toDateObj) {
        check(tableObj);
        if (condCmp(GE, fromDateObj, toDateObj, 159, 9, 22)) {
            throw err(160, 13, "credit.migration: the second date must be after the first");
        }
        List<?> table = (List<?>) tableObj;
        Map<String, String> atFrom = snapshot(table, fromDateObj);
        Map<String, String> atTo = snapshot(table, toDateObj);
        if (atFrom.isEmpty()) {
            throw err(165, 13,
                    "credit.migration: no rows dated " + GbPrint.format(fromDateObj)
                            + " -- comparing against an empty date reports 100% attrition");
        }
        if (atTo.isEmpty()) {
            throw err(169, 13,
                    "credit.migration: no rows dated " + GbPrint.format(toDateObj)
                            + " -- comparing against an empty date reports 100% attrition");
        }

        Map<String, Map<String, GbNumber>> counts = new LinkedHashMap<>();
        Map<String, GbNumber> starting = new LinkedHashMap<>();
        Map<String, GbNumber> unobserved = new LinkedHashMap<>();
        for (String b : BUCKETS) {
            starting.put(b, GbNumber.integer(0));
            unobserved.put(b, GbNumber.integer(0));
            Map<String, GbNumber> inner = new LinkedHashMap<>();
            for (String c : BUCKETS) {
                inner.put(c, GbNumber.integer(0));
            }
            counts.put(b, inner);
        }

        long moved = 0;
        for (Map.Entry<String, String> entry : atFrom.entrySet()) {
            String id = entry.getKey();
            String was = entry.getValue();
            starting.put(was, GbNumber.integer(starting.get(was).exactValue().longValue() + 1L));
            String now = atTo.get(id);
            if (now == null) {
                unobserved.put(was, GbNumber.integer(unobserved.get(was).exactValue().longValue() + 1L));
            } else {
                if (isAbsorbing(was) && !now.equals(was)) {
                    throw err(193, 21,
                            "credit.migration: loan " + id + " left the " + was + " bucket for " + now
                                    + " -- absorbing states do not roll");
                }
                Map<String, GbNumber> row = counts.get(was);
                row.put(now, GbNumber.integer(row.get(now).exactValue().longValue() + 1L));
                moved++;
            }
        }

        long entered = 0;
        for (String id : atTo.keySet()) {
            if (!atFrom.containsKey(id)) {
                entered++;
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("from", fromDateObj);
        out.put("to", toDateObj);
        out.put("buckets", buckets());
        out.put("counts", counts);
        out.put("starting", starting);
        out.put("unobserved", unobserved);
        out.put("observed", GbNumber.integer(moved));
        out.put("entered", GbNumber.integer(entered));
        out.put("total", GbNumber.integer(atFrom.size()));
        return out;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> rollRates(Object tableObj, Object fromDateObj, Object toDateObj) {
        Map<String, Object> m = migration(tableObj, fromDateObj, toDateObj);
        Map<String, GbNumber> starting = (Map<String, GbNumber>) m.get("starting");
        Map<String, GbNumber> unobserved = (Map<String, GbNumber>) m.get("unobserved");
        Map<String, Map<String, GbNumber>> counts = (Map<String, Map<String, GbNumber>>) m.get("counts");

        Map<String, Map<String, Object>> rates = new LinkedHashMap<>();
        Map<String, Object> lost = new LinkedHashMap<>();
        for (String b : BUCKETS) {
            GbNumber n = starting.get(b);
            boolean empty = n.compare(GbNumber.integer(0)) == GbNumber.Order.EQUAL;
            Map<String, Object> inner = new LinkedHashMap<>();
            for (String c : BUCKETS) {
                if (empty) {
                    inner.put(c, UNKNOWN);
                } else {
                    inner.put(c, counts.get(b).get(c).divide(n));
                }
            }
            rates.put(b, inner);
            if (empty) {
                lost.put(b, UNKNOWN);
            } else {
                lost.put(b, unobserved.get(b).divide(n));
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("from", m.get("from"));
        out.put("to", m.get("to"));
        out.put("buckets", buckets());
        out.put("rates", rates);
        out.put("unobserved", lost);
        out.put("starting", starting);
        return out;
    }

    private static Map<String, String> snapshot(List<?> table, Object onDateObj) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Object item : table) {
            Map<?, ?> row = (Map<?, ?>) item;
            Object asOf = recGet(row, "as_of");
            if (condCmp(EQ, asOf, onDateObj, 241, 13, 25)) {
                out.put(GbPrint.format(row.get("id")), (String) row.get("status"));
            }
        }
        return out;
    }

    public static Map<String, Object> vintage(Object tableObj, Object specObj) {
        check(tableObj);
        if (!(specObj instanceof Map<?, ?> spec)) {
            throw err(280, 13, "credit.vintage expects a spec record");
        }
        List<Object> bad;
        Object badObj = recGet(spec, "bad");
        if (isUnknown(badObj)) {
            bad = new ArrayList<>(DEFAULT_BAD);
        } else {
            bad = new ArrayList<>(GbOps.iterable(badObj, site(286, 9)));
        }
        for (Object b : bad) {
            if (!(b instanceof String s) || !BUCKETS.contains(s)) {
                throw err(288, 17, "credit.vintage: " + GbPrint.format(b) + " is not a bucket");
            }
        }
        Object basisObj = recGet(spec, "basis");
        if (isUnknown(basisObj)) {
            throw err(293, 13,
                    "credit.vintage needs a basis: \"original\" divides by the"
                            + " cohort as it was written, \"outstanding\" by what is still"
                            + " on the book, and they are different curves");
        }
        if (!condCmp(EQ, basisObj, "original", 297, 9, 18)
                && !condCmp(EQ, basisObj, "outstanding", 297, 9, 43)) {
            throw err(298, 13, "credit.vintage: basis must be \"original\" or \"outstanding\"");
        }
        String basis = (String) basisObj;
        Object grainRaw = recGet(spec, "cohort_by");
        Object grainObj = isUnknown(grainRaw) ? "month" : grainRaw;

        List<?> table = (List<?>) tableObj;
        Map<String, Long> firstBad = new LinkedHashMap<>();
        Map<String, String> cohortOf = new LinkedHashMap<>();
        Map<String, Long> topAge = new LinkedHashMap<>();
        Map<String, Long> alive = new LinkedHashMap<>();

        for (Object item : table) {
            Map<?, ?> row = (Map<?, ?>) item;
            String id = GbPrint.format(row.get("id"));
            GbNumber ageNum = Dates.between(row.get("opened"), row.get("as_of"), "months");
            long age = ageNum.exactValue().longValue();
            if (age < 0) {
                throw err(315, 17,
                        "credit.vintage: loan " + id + " is observed on "
                                + GbPrint.format(row.get("as_of")) + ", before it was opened");
            }
            String c = cohortLabel(row.get("opened"), grainObj);
            cohortOf.put(id, c);
            Long prevTop = topAge.get(c);
            if (prevTop == null || age > prevTop) {
                topAge.put(c, age);
            }
            Object status = row.get("status");
            if (bad.contains(status)) {
                Long prior = firstBad.get(id);
                if (prior == null || age < prior) {
                    firstBad.put(id, age);
                }
            }
            if (!isAbsorbing(status)) {
                Long was = alive.get(id);
                if (was == null || age > was) {
                    alive.put(id, age);
                }
            }
        }

        Map<String, Long> size = new LinkedHashMap<>();
        Map<String, List<String>> members = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : cohortOf.entrySet()) {
            String id = entry.getKey();
            String c = entry.getValue();
            size.put(c, size.getOrDefault(c, 0L) + 1L);
            members.computeIfAbsent(c, k -> new ArrayList<>()).add(id);
        }

        List<String> labels = new ArrayList<>(size.keySet());
        Collections.sort(labels);

        Map<String, List<Map<String, Object>>> series = new LinkedHashMap<>();
        for (String c : labels) {
            List<Map<String, Object>> points = new ArrayList<>();
            long maxAge = topAge.get(c);
            long cohortSize = size.get(c);
            List<String> cohortMembers = members.get(c);
            for (long age = 0; age <= maxAge; age++) {
                long badN = 0;
                long onBook = 0;
                for (String id : cohortMembers) {
                    Long fb = firstBad.get(id);
                    boolean isBad = fb != null && fb <= age;
                    if (isBad) {
                        badN++;
                    }
                    Long a = alive.get(id);
                    if (isBad || (a != null && a >= age)) {
                        onBook++;
                    }
                }
                long denominator = "outstanding".equals(basis) ? onBook : cohortSize;
                Object rate = denominator > 0
                        ? GbNumber.integer(badN).divide(GbNumber.integer(denominator))
                        : UNKNOWN;
                Map<String, Object> point = new LinkedHashMap<>();
                point.put("age", GbNumber.integer(age));
                point.put("cohort_size", GbNumber.integer(cohortSize));
                point.put("at_risk", GbNumber.integer(denominator));
                point.put("bad", GbNumber.integer(badN));
                point.put("rate", rate);
                points.add(point);
            }
            series.put(c, points);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cohorts", labels);
        out.put("basis", basis);
        out.put("bad", bad);
        out.put("series", series);
        return out;
    }

    private static String cohortLabel(Object dateObj, Object grainObj) {
        if (condCmp(EQ, grainObj, "year", 399, 9, 18)) {
            GbDateTime d = requireDate(400, 27, dateObj);
            return Integer.toString(d.value().getYear());
        }
        if (condCmp(EQ, grainObj, "quarter", 402, 9, 18)) {
            GbDateTime d = requireDate(403, 27, dateObj);
            int q = ((d.value().getMonthValue() - 1) / 3) + 1;
            return d.value().getYear() + "-Q" + q;
        }
        if (condCmp(EQ, grainObj, "month", 405, 9, 18)) {
            GbDateTime d = requireDate(406, 27, dateObj);
            return d.value().getYear() + "-" + pad2(d.value().getMonthValue());
        }
        // Native credit.bas:408 shares _cohort_label with losses() and keeps the credit.vintage message.
        throw err(408, 9, "credit.vintage: cohort_by must be month, quarter or year");
    }

    private static String pad2(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }

    public static Map<String, Object> losses(Object tableObj, Object specObj) {
        check(tableObj);
        Object grainObj = "month";
        if (specObj instanceof Map<?, ?> spec) {
            Object rawGrain = recGet(spec, "cohort_by");
            if (!isUnknown(rawGrain)) {
                grainObj = rawGrain;
            }
        }
        List<?> table = (List<?>) tableObj;
        Map<String, GbDateTime> wroteOff = new LinkedHashMap<>();
        Map<String, String> cohortOf = new LinkedHashMap<>();
        Map<String, Money> gross = new LinkedHashMap<>();
        Map<String, Money> recovered = new LinkedHashMap<>();

        for (Object item : table) {
            Map<?, ?> row = (Map<?, ?>) item;
            String id = GbPrint.format(recGet(row, "id"));
            cohortOf.put(id, cohortLabel(recGet(row, "opened"), grainObj));
            if ("charged_off".equals(recGet(row, "status")) && !wroteOff.containsKey(id)) {
                Object bObj = recGet(row, "balance");
                if (!(bObj instanceof Money b)) {
                    throw err(444, 21,
                            "credit.losses: loan " + id + " is charged off with no"
                                    + " balance -- the amount written off is the number");
                }
                wroteOff.put(id, requireDate(447, 33, recGet(row, "as_of")));
                gross.put(id, b);
            }
        }

        for (Object item : table) {
            Map<?, ?> row = (Map<?, ?>) item;
            String id = GbPrint.format(recGet(row, "id"));
            Object rObj = recGet(row, "recovery");
            if (!isUnknown(rObj)) {
                if (!(rObj instanceof Money r)) {
                    throw err(456, 21, "credit.losses: loan " + id + " has a recovery that is not money");
                }
                GbDateTime off = wroteOff.get(id);
                GbDateTime asOf = requireDate(459, 40, recGet(row, "as_of"));
                if (off == null || asOf.compareTo(off) <= 0) {
                    throw err(460, 21,
                            "credit.losses: loan " + id + " reports a recovery on "
                                    + GbPrint.format(asOf) + " that is not after a charge-off"
                                    + " -- money before the write-off is a payment");
                }
                Object prior = recovered.get(id);
                if (prior == null) {
                    prior = r.multiply(GbNumber.integer(0));
                }
                recovered.put(id, (Money) GbOps.arithmetic(ADD, prior, r, site(467, 45)));
            }
        }

        Map<String, Map<String, Object>> byCohort = new LinkedHashMap<>();
        long totalN = 0;
        for (String id : wroteOff.keySet()) {
            String c = cohortOf.get(id);
            Money g = gross.get(id);
            Map<String, Object> slot = byCohort.get(c);
            if (slot == null) {
                Money zero = g.multiply(GbNumber.integer(0));
                slot = new LinkedHashMap<>();
                slot.put("cohort", c);
                slot.put("count", GbNumber.integer(0));
                slot.put("gross", zero);
                slot.put("recoveries", zero);
                slot.put("net", zero);
                byCohort.put(c, slot);
            }
            GbNumber prevCount = (GbNumber) slot.get("count");
            Object newGross = GbOps.arithmetic(ADD, slot.get("gross"), g, site(481, 40));
            Object newRec = slot.get("recoveries");
            Money rec = recovered.get(id);
            if (rec != null) {
                newRec = GbOps.arithmetic(ADD, newRec, rec, site(484, 51));
            }
            slot.put("count", GbNumber.integer(prevCount.exactValue().longValue() + 1L));
            slot.put("gross", newGross);
            slot.put("recoveries", newRec);
            slot.put("net", GbOps.arithmetic(SUBTRACT, newGross, newRec, site(489, 32)));
            totalN++;
        }

        List<String> cohorts = new ArrayList<>(byCohort.keySet());
        Collections.sort(cohorts);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("cohorts", cohorts);
        out.put("by_cohort", byCohort);
        out.put("count", GbNumber.integer(totalN));
        return out;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> observe(Object bookObj, Object datesListObj, Object methodObj) {
        if (!(bookObj instanceof List<?> book) || book.isEmpty()) {
            throw err(508, 13, "credit.observe expects a non-empty array of loans");
        }
        if (!(methodObj instanceof String method) || !METHODS.contains(method)) {
            throw err(511, 13, "credit.observe: method must be \"mba\" or \"ots\"");
        }

        List<Map<String, Object>> table = new ArrayList<>();
        for (Object itemObj : book) {
            Object id = idx(itemObj, "id", 515, 22);
            Object loanObj = idx(itemObj, "loan", 516, 22);
            if (isUnknown(id) || isUnknown(loanObj)) {
                throw err(518, 17, "credit.observe: each entry needs an id and a loan");
            }
            Object eventsRaw = idx(itemObj, "events", 520, 26);
            Object eventsObj = isUnknown(eventsRaw) ? List.of() : eventsRaw;

            Object ppyObj = dot(loanObj, "periods_per_year", 524, 29, 32);
            Object monthsPerObj = GbOps.arithmetic(DIVIDE, GbNumber.integer(12), ppyObj, site(524, 29));
            GbNumber floored = GbOps.floor(monthsPerObj, site(525, 27));
            GbNumber monthsPerNum = (GbNumber) monthsPerObj;
            if (monthsPerNum.compare(floored) != GbNumber.Order.EQUAL) {
                throw err(526, 17,
                        "credit.observe: " + GbPrint.format(ppyObj) + " periods a"
                                + " year does not fall on month boundaries -- due dates"
                                + " cannot be dated");
            }
            long monthsPer = floored.exactValue().longValue();

            Map<String, Object> l = (Map<String, Object>) loanObj;
            List<Finance.Installment> sched;
            try {
                sched = Lending.schedule(l);
            } catch (org.gbasic.migration.runtime.GbError ge) {
                throw translateFinanceError(ge);
            }
            Object principalObj = dot(l, "principal", 530, 25, 27);
            Object zeroObj = GbOps.arithmetic(MULTIPLY, principalObj, GbNumber.integer(0), site(530, 39));
            Object openedObj = dot(l, "opened", 538, 28, 31);

            List<?> datesList = GbOps.iterable(datesListObj, site(532, 13));
            for (Object onDateObj : datesList) {
                if (condCmp(LT, onDateObj, openedObj, 538, 17, 28)) {
                    continue;
                }
                List<?> events = GbOps.iterable(eventsObj, site(542, 17));
                List<Object> soFar = new ArrayList<>();
                for (Object eObj : events) {
                    Object eOnObj = idx(eObj, "on", 543, 25);
                    if (condCmp(LE, eOnObj, onDateObj, 543, 21, 32)) {
                        soFar.add(eObj);
                    }
                }
                Map<String, Object> st = Lending.apply(l, soFar, false);
                Object paid = GbOps.arithmetic(
                        ADD,
                        GbOps.arithmetic(ADD, st.get("paid_principal"), st.get("paid_interest"), site(549, 44)),
                        st.get("paid_fees"),
                        site(549, 68));
                List<Object> unpaid = new ArrayList<>();
                Object cumulative = zeroObj;
                for (int k = 0; k < sched.size(); k++) {
                    cumulative = GbOps.arithmetic(ADD, cumulative, sched.get(k).payment(), site(553, 39));
                    Object dueOn = GbOps.arithmetic(
                            ADD,
                            openedObj,
                            GbDuration.fromTotals((long) (k + 1) * monthsPer, 0),
                            site(554, 35));
                    if (condCmp(LE, dueOn, onDateObj, 555, 21, 30)
                            && condCmp(GbOps.Comparison.GT, cumulative, paid, 555, 21, 56)) {
                        unpaid.add(dueOn);
                    }
                }
                String status = bucket(unpaid, onDateObj, method);
                Object bal = st.get("balance");
                if (condCmp(LE, bal, zeroObj, 560, 17, 24)) {
                    status = "paid_off";
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", id);
                row.put("opened", openedObj);
                row.put("as_of", onDateObj);
                row.put("status", status);
                row.put("balance", bal);
                table.add(row);
            }
        }
        return table;
    }

    private static boolean isMissing(Map<?, ?> map, String key) {
        if (!map.containsKey(key)) {
            return true;
        }
        Object v = map.get(key);
        return v == null || v == UNKNOWN;
    }

    private static GbNumber asNumber(Object v) {
        if (v instanceof GbNumber n) {
            return n;
        }
        if (v instanceof Long l) {
            return GbNumber.integer(l);
        }
        if (v instanceof Integer i) {
            return GbNumber.integer(i);
        }
        if (v instanceof Double d) {
            return GbNumber.inexact(d);
        }
        throw runtimeErr(524, 31, "division requires numeric operands");
    }

    private static GbDateTime requireDate(int line, int col, Object v) {
        if (v instanceof GbDateTime dt) {
            return dt;
        }
        throw runtimeErr(line, col, "field access expects a record or datetime");
    }

    private static GbDateTime requireDateCompare(int line, int col, Object left, Object right) {
        if (left instanceof GbDateTime l && right instanceof GbDateTime) {
            return l;
        }
        throw runtimeErr(line, col, "date/time comparison requires date/time values");
    }

    private static String typeName(Object v) {
        if (v == null) {
            return "nothing";
        }
        if (v instanceof Number) {
            return "number";
        }
        return GbKinds.type(v);
    }

    private static GbRuntimeException translateFinanceError(org.gbasic.migration.runtime.GbError ge) {
        String msg = ge.getMessage() == null ? "" : ge.getMessage();
        if (msg.contains("expects a whole number of periods, 1 or more")) {
            return new GbRuntimeException(2000, msg, "stdlib/finance.bas", 45, 13);
        }
        if (msg.equals("money scale factor is not a number")) {
            return new GbRuntimeException(1003, msg, "stdlib/finance.bas", 117, 26);
        }
        if (msg.equals("finance.schedule expects the present value as money")) {
            return new GbRuntimeException(2000, msg, "stdlib/finance.bas", 656, 13);
        }
        return new GbRuntimeException(2000, msg, "stdlib/finance.bas", 45, 13);
    }

    private static GbRuntimeException err(int line, int col, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, col);
    }

    private static GbRuntimeException runtimeErr(int line, int col, String message) {
        return new GbRuntimeException(1003, message, SOURCE, line, col);
    }
}
