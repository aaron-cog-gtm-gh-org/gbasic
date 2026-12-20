package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint.Missing;

/**
 * {@code {string "LAYOUT"}value}: date parts UPPERCASE, time parts lowercase; one or two letters
 * a number, three a short name, four a long name (src/eval.c datetime_render_layout).
 */
public final class GbDateLayout {
    private static final String[] MONTH_SHORT = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep",
        "Oct", "Nov", "Dec"};
    private static final String[] DAY_SHORT = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
    private static final String[] DAY_LONG = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday",
        "Saturday"};

    private GbDateLayout() {}

    /** The modifier with its argument list: exactly one text layout, and only for a datetime. */
    public static String string(Object value, Object... layouts) {
        if (!(value instanceof GbDateTime dt)) {
            throw new GbTimeError("a layout applies to a date or time, and this is " + typeName(value)
                    + "; `{string}` with no argument renders any value", "modifier");
        }
        if (layouts.length != 1) {
            throw new GbTimeError("`{string}` takes ONE layout -- a list of layouts is for reading, as in"
                    + " `{date \"A\", \"B\"}`", "modifier");
        }
        if (!(layouts[0] instanceof String layout)) {
            throw new GbTimeError("`{string}`'s layout must be text", "modifier");
        }
        return render(dt, layout);
    }

    /** builtin_type_name for the kinds a migrated value can hold. */
    static String typeName(Object value) {
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Number || value instanceof GbNumber) {
            return "number";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Map<?, ?>) {
            return "record";
        }
        if (value instanceof GbDuration) {
            return "duration";
        }
        if (value instanceof Money) {
            return "money";
        }
        if (value == null || value == Missing.NOTHING) {
            return "nothing";
        }
        if (value == Missing.UNKNOWN) {
            return "unknown";
        }
        return value.getClass().getSimpleName();
    }

    public static String render(GbDateTime dt, String layout) {
        StringBuilder out = new StringBuilder();
        boolean meridiem = hasMeridiem(layout);
        int year = dt.value().getYear();
        int month = dt.value().getMonthValue();
        int day = dt.value().getDayOfMonth();
        int hour = dt.value().getHour();
        int p = 0;
        while (p < layout.length()) {
            char c = layout.charAt(p);
            if (!isAsciiLetter(c)) {
                out.append(c);
                p++;
                continue;
            }
            int n;
            switch (c) {
                case 'Y' -> {
                    n = run(layout, p, 'Y', 4);
                    needsDate(dt, "Y");
                    if (n == 4) {
                        out.append(String.format(Locale.ROOT, "%04d", year));
                    } else if (n == 2) {
                        out.append(String.format(Locale.ROOT, "%02d", year % 100));
                    } else {
                        throw unknownToken(layout, p);
                    }
                }
                case 'M' -> {
                    n = run(layout, p, 'M', 4);
                    needsDate(dt, "M");
                    out.append(switch (n) {
                        case 1 -> Integer.toString(month);
                        case 2 -> String.format(Locale.ROOT, "%02d", month);
                        case 3 -> MONTH_SHORT[month - 1];
                        default -> GbCalendar.MONTH_LONG[month - 1];
                    });
                }
                case 'D' -> {
                    n = run(layout, p, 'D', 4);
                    needsDate(dt, "D");
                    int sunday0 = dt.value().getDayOfWeek().getValue() % 7;
                    out.append(switch (n) {
                        case 1 -> Integer.toString(day);
                        case 2 -> String.format(Locale.ROOT, "%02d", day);
                        case 3 -> DAY_SHORT[sunday0];
                        default -> DAY_LONG[sunday0];
                    });
                }
                case 'h' -> {
                    n = run(layout, p, 'h', 2);
                    int h = hour;
                    if (meridiem) {
                        h = h % 12 == 0 ? 12 : h % 12;
                    }
                    out.append(n == 1 ? Integer.toString(h) : String.format(Locale.ROOT, "%02d", h));
                }
                case 'm' -> {
                    n = run(layout, p, 'm', 2);
                    int minute = dt.value().getMinute();
                    out.append(n == 1 ? Integer.toString(minute) : String.format(Locale.ROOT, "%02d", minute));
                }
                case 's' -> {
                    n = run(layout, p, 's', 2);
                    int second = dt.value().getSecond();
                    out.append(n == 1 ? Integer.toString(second) : String.format(Locale.ROOT, "%02d", second));
                }
                case 'a', 'A', 'p', 'P' -> {
                    char next = p + 1 < layout.length() ? layout.charAt(p + 1) : '\0';
                    if (next != 'm' && next != 'M') {
                        throw unknownToken(layout, p);
                    }
                    boolean upper = next == 'M';
                    out.append(hour >= 12 ? (upper ? "PM" : "pm") : (upper ? "AM" : "am"));
                    n = 2;
                }
                default -> throw unknownToken(layout, p);
            }
            p += n;
        }
        return out.toString();
    }

    private static void needsDate(GbDateTime dt, String token) {
        if (dt.timeOnly()) {
            throw new GbTimeError("`" + token + "` needs a date and this is a time-only value", "modifier");
        }
    }

    private static GbTimeError unknownToken(String layout, int p) {
        int q = p;
        while (q < layout.length() && isAsciiLetter(layout.charAt(q))) {
            q++;
        }
        String runText = layout.substring(p, Math.min(q, p + 24));
        return new GbTimeError("`" + runText + "` is not a date layout token -- the tokens are YYYY YY,"
                + " M MM MMM MMMM, D DD DDD DDDD, h hh, m mm, s ss and am/pm,"
                + " and anything else goes outside the layout", "modifier");
    }

    private static int run(String layout, int p, char c, int cap) {
        int n = 0;
        while (p + n < layout.length() && layout.charAt(p + n) == c && n < cap) {
            n++;
        }
        return n;
    }

    private static boolean hasMeridiem(String layout) {
        for (int i = 0; i + 1 < layout.length(); i++) {
            char a = layout.charAt(i);
            char b = layout.charAt(i + 1);
            if ((a == 'a' || a == 'A' || a == 'p' || a == 'P') && (b == 'm' || b == 'M')) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }
}
