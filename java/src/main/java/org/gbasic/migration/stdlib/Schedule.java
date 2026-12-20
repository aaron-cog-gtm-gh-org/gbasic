package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbText;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Schedule {
    private static final String SOURCE = "stdlib/schedule.bas";
    private static final int BREAK_PASS_LIMIT = 50;
    private static final int SLOT_LIMIT = 2000;
    private static final GbDuration ZERO = GbDuration.exactSeconds(0);

    private Schedule() {}

    public static List<Map<String, Object>> slots(Object day, Map<?, ?> spec, Map<?, ?> cal) {
        Object hours = hoursOrError(cal);
        GbDateTime dd = day(day, 66, 9);
        Object cur = Dates.atLocated(dd, field(hours, "open", 67, 33));
        GbDateTime closing = Dates.atLocated(dd, field(hours, "close", 68, 37));
        Object gap = spec.containsKey("gap") ? spec.get("gap") : ZERO;
        List<BreakWindow> breaks = dayBreaks(dd, spec);
        List<Map<String, Object>> out = new ArrayList<>();
        for (int guard = 0; guard < SLOT_LIMIT; guard++) {
            Object length = field(spec, "length", 78, 33);
            Object start = bump(cur, length, breaks);
            Object end = plus(start, length, 79, 21);
            if (comparisonCondition(end, closing, 80, 19, 13) > 0) {
                return out;
            }
            out.add(record("starts", start, "ends", end));
            cur = plus(end, gap, 84, 22);
        }
        return out;
    }

    public static Map<String, Object> layout(Map<?, ?> plan, List<?> days, Map<?, ?> cal) {
        Object hours = hoursOrError(cal);
        Object gap = plan.containsKey("gap") ? plan.get("gap") : ZERO;
        List<?> sessions = array(field(plan, "sessions", 95, 24),
                "count: argument must be a string, array, or record", days.isEmpty() ? 130 : 100,
                days.isEmpty() ? 18 : 19);
        List<Map<String, Object>> scheduled = new ArrayList<>();
        List<Object> unplaced = new ArrayList<>();
        int si = 0;
        for (int di = 1; di <= days.size(); di++) {
            if (si >= sessions.size()) {
                break;
            }
            GbDateTime dd = day(days.get(di - 1), 103, 13);
            GbDateTime opening = Dates.atLocated(dd, field(hours, "open", 104, 41));
            GbDateTime closing = Dates.atLocated(dd, field(hours, "close", 105, 41));
            List<BreakWindow> breaks = dayBreaks(dd, plan);
            Object cur = opening;
            while (si < sessions.size()) {
                Object session = sessions.get(si);
                Object length = field(session, "length", 110, 34);
                Object start = bump(cur, length, breaks);
                Object end = plus(start, length, 111, 25);
                if (comparisonCondition(end, closing, 112, 23, 17) <= 0) {
                    scheduled.add(record("name", field(session, "name", 113, 48), "starts", start, "ends", end,
                            "day", di));
                    cur = plus(end, gap, 114, 30);
                    si++;
                } else {
                    Object fresh = bump(opening, length, breaks);
                    if (comparisonCondition(plus(fresh, length, 121, 28), closing, 121, 39, 21) <= 0) {
                        break;
                    }
                    unplaced.add(field(session, "name", 122, 43));
                    si++;
                }
            }
        }
        while (si < sessions.size()) {
            unplaced.add(field(sessions.get(si), "name", 131, 42));
            si++;
        }
        return record("scheduled", scheduled, "unplaced", unplaced);
    }

    private record BreakWindow(GbDateTime start, Object end) {}

    private static Object hoursOrError(Map<?, ?> cal) {
        if (!cal.containsKey("hours")) {
            throw new GbError("schedule: the calendar has no hours: { open:, close: } window", 2000, SOURCE, 25, 13);
        }
        return cal.get("hours");
    }

    private static List<BreakWindow> dayBreaks(GbDateTime dd, Map<?, ?> holder) {
        List<BreakWindow> out = new ArrayList<>();
        if (holder.containsKey("breaks")) {
            for (Object item : array(holder.get("breaks"),
                    "for in expects an array, a file, an sql block or a csv source", 37, 9)) {
                GbDateTime start = Dates.atLocated(dd, field(item, "at", 38, 32));
                out.add(new BreakWindow(start, plus(start, field(item, "length", 39, 45), 39, 42)));
            }
        }
        return out;
    }

    private static Object bump(Object cur, Object length, List<BreakWindow> breaks) {
        boolean moved = true;
        for (int guard = 0; moved && guard < BREAK_PASS_LIMIT; guard++) {
            moved = false;
            for (BreakWindow window : breaks) {
                Integer startToBreakEnd = compare(cur, window.end(), 55, 22);
                if (startToBreakEnd != null && startToBreakEnd >= 0) {
                    continue;
                }
                Integer endToBreakStart = compare(plus(cur, length, 55, 35), window.start(), 55, 44);
                if (endToBreakStart != null && endToBreakStart <= 0) {
                    continue;
                }
                if (startToBreakEnd == null || endToBreakStart == null) {
                    throw error("unknown cannot be used as a condition", 55, 17);
                }
                cur = window.end();
                moved = true;
            }
        }
        return cur;
    }

    private static GbDateTime day(Object value, int line, int column) {
        try {
            return Dates.at(value, ZERO);
        } catch (IllegalArgumentException e) {
            throw error(e.getMessage(), line, column);
        }
    }

    private static Object plus(Object left, Object value, int line, int column) {
        if (left == UNKNOWN || value == UNKNOWN) {
            return UNKNOWN;
        }
        if (left instanceof String || value instanceof String) {
            return GbText.concat(left, value);
        }
        if (left instanceof GbDateTime date && value instanceof GbDuration duration) {
            return date.plus(duration);
        }
        throw error("arithmetic operator '+' expected number but got datetime", line, column);
    }

    private static Integer compare(Object a, Object b, int line, int column) {
        if (a == UNKNOWN || b == UNKNOWN) {
            return null;
        }
        if (a instanceof GbDateTime date && b instanceof GbDateTime other) {
            return date.compareTo(other);
        }
        if (a instanceof String text && b instanceof String other) {
            return text.compareTo(other);
        }
        throw error("date/time comparison requires date/time values", line, column);
    }

    private static int comparisonCondition(Object a, GbDateTime b, int line, int operatorColumn, int ifColumn) {
        Integer order = compare(a, b, line, operatorColumn);
        if (order == null) {
            throw error("unknown cannot be used as a condition", line, ifColumn);
        }
        return order;
    }

    private static Object field(Object value, String name, int line, int column) {
        if (!(value instanceof Map<?, ?> row)) {
            throw error("field access expects a record", line, column);
        }
        if (!row.containsKey(name)) {
            throw error("unknown record field: " + name, line, column);
        }
        return row.get(name);
    }

    private static List<?> array(Object value, String message, int line, int column) {
        if (value instanceof List<?> list) {
            return list;
        }
        throw error(message, line, column);
    }

    private static GbError error(String message, int line, int column) {
        return new GbError(message, 1003, SOURCE, line, column);
    }
}
