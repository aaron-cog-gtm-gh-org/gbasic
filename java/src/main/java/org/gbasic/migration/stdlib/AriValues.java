package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;

final class AriValues {
    private static final String CORE = "([0-9]{1,3}(\\.[0-9]{3})+,[0-9]{2}|[0-9,]+\\.[0-9]{2})";
    static final List<Ari.MoneyPattern> MONEY = List.of(
            new Ari.MoneyPattern("<[ ]*\\$?[ ]*" + CORE + "[ ]*>", true, ""),
            new Ari.MoneyPattern("\\([ ]*\\$?[ ]*" + CORE + "[ ]*\\)", true, ""),
            new Ari.MoneyPattern("\\$?[ ]*" + CORE + "[ ]*CR", true, "credit"),
            new Ari.MoneyPattern("\\$?[ ]*" + CORE + "[ ]*DR", false, "debit"),
            new Ari.MoneyPattern("\\$?[ ]*" + CORE + "[ ]*-", true, ""),
            new Ari.MoneyPattern("-[ ]*\\$[ ]*" + CORE, true, ""),
            new Ari.MoneyPattern("\\$[ ]*-[ ]*" + CORE, true, ""),
            new Ari.MoneyPattern("-[ ]*" + CORE, true, ""),
            new Ari.MoneyPattern("\\$[ ]*" + CORE, false, ""),
            new Ari.MoneyPattern(CORE, false, ""));
    static final List<Ari.DatePattern> DATES = List.of(
            new Ari.DatePattern("([0-9]{4})-([0-9]{2})-([0-9]{2})", "iso", false),
            new Ari.DatePattern("([0-9]{1,2})[-/. ]([A-Za-z]{3})[-/. ]([0-9]{4})", "dmy_name", false),
            new Ari.DatePattern("([A-Za-z]{3})[-/. ]([0-9]{1,2})[-/. ]([0-9]{4})", "mdy_name", false),
            new Ari.DatePattern("([0-9]{1,2})[/.-]([0-9]{1,2})[/.-]([0-9]{4})", "numeric", true));
    private static final List<Pattern> SHORT = List.of(
            Pattern.compile("(?<![0-9])([0-9]{1,2})([/.-])([0-9]{1,2})[/.-]([0-9]{2})(?![0-9])"),
            Pattern.compile("(?<![0-9])([0-9]{1,2})([-/. ])([A-Za-z]{3})[-/. ]([0-9]{2})(?![0-9])"),
            Pattern.compile("(?<![A-Za-z])([A-Za-z]{3})([-/. ])([0-9]{1,2})[-/. ]([0-9]{2})(?![0-9])"));
    private static final List<String> MONTHS = List.of("JAN", "FEB", "MAR", "APR", "MAY", "JUN",
            "JUL", "AUG", "SEP", "OCT", "NOV", "DEC");
    private static final Pattern INTEGER = Pattern.compile(
            "-?[0-9]{1,3}(,[0-9]{3})+|-?[0-9]{1,3}(\\.[0-9]{3})+|-?[0-9]+");
    private static final Pattern DECIMAL = Pattern.compile("-?[0-9]{1,3}(\\.[0-9]{3})+,[0-9]+|-?[0-9,]+\\.[0-9]+");
    private static final Pattern OVERFLOW = Pattern.compile("(^|[ ])[*#]{3,}([ ]|$)");

    record Value(Object value, String why, int start, int end) {}

    private AriValues() {}

    static Value text(String span) {
        String trimmed = span.trim();
        int start = trimmed.isEmpty() ? 0 : span.indexOf(trimmed);
        return new Value(trimmed, "", start, start + trimmed.length());
    }

    static Value convert(String span, String type, boolean last, Map<String, Ari.CustomType> types,
                         Map<String, String> usings) {
        if (type.isEmpty() || type.equals("text")) {
            return text(span);
        }
        String effective = type;
        String dialect = "";
        String binding = usings.get(type);
        if (binding != null) {
            if (Ari.typeDialects().getOrDefault(type, List.of()).contains(binding)) {
                dialect = binding;
            } else {
                effective = binding;
            }
        }
        Ari.CustomType custom = types.get(effective);
        if (custom != null) {
            for (Ari.Rule rule : custom.rules()) {
                Pattern pattern = Pattern.compile(rule.re());
                Matcher m = pattern.matcher(span);
                if (!m.find()) {
                    continue;
                }
                String raw = m.group();
                if (!rule.repl().isEmpty()) {
                    raw = pattern.matcher(raw).replaceAll(rule.repl());
                } else if (m.groupCount() > 0 && m.group(1) != null) {
                    raw = m.group(1);
                }
                if (custom.base().equals("date")) {
                    Value date = date(raw, rule.dialect());
                    return date.value == UNKNOWN ? date
                            : new Value(typedDate((String) date.value), "", m.start(), m.end());
                }
                GbNumber amount = amount(raw, rule.neg());
                if (amount != null) {
                    return new Value(custom.base().equals("money") ? money(amount) : amount, "", m.start(), m.end());
                }
            }
            return missing("no-rule-matched");
        }
        if (effective.equals("date")) {
            Value date = date(span, dialect);
            if (date.why.equals("no-date-found")) {
                date = shortDate(span, dialect, usings.get("century"));
            }
            if (date.value == UNKNOWN) {
                String sentinel = usings.get("no date");
                int at = sentinel == null ? -1 : span.indexOf(sentinel);
                return at < 0 ? date : new Value(NOTHING, "", at, at + sentinel.length());
            }
            return new Value(typedDate((String) date.value), "", date.start, date.end);
        }
        Value got;
        String failure;
        switch (effective) {
            case "money":
                got = moneyIn(span, last, dialect);
                failure = "malformed-money";
                break;
            case "integer":
            case "decimal":
                got = numberIn(span, last, effective.equals("decimal"));
                failure = "no-" + effective + "-found";
                break;
            default:
                return text(span);
        }
        if (got == null) {
            return missing(failure);
        }
        if (last && OVERFLOW.matcher(span.substring(got.end)).find()) {
            return new Value(UNKNOWN, "overflow-after-" + effective, got.start, got.end);
        }
        return effective.equals("money") ? new Value(money((GbNumber) got.value), "", got.start, got.end) : got;
    }

    private static GbNumber amount(String digits, boolean negate) {
        String clean = digits.lastIndexOf(',') > digits.lastIndexOf('.')
                ? digits.replace(".", "").replace(',', '.') : digits.replace(",", "");
        try {
            GbNumber result = GbNumber.parse(clean);
            return negate ? GbNumber.integer(0).calculate(GbNumber.Operator.SUBTRACT, result, warning -> {}) : result;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Money money(GbNumber amount) {
        return Money.of(Money.Unit.iso("USD"), amount);
    }

    private static boolean digit(String text, int index) {
        return index >= 0 && index < text.length() && text.charAt(index) >= '0' && text.charAt(index) <= '9';
    }

    private static boolean separator(String text, int index) {
        return index >= 0 && index < text.length() && ".,".indexOf(text.charAt(index)) >= 0;
    }

    private static boolean partial(String text, int start, int end) {
        return digit(text, start - 1) || separator(text, start - 1) && digit(text, start - 2)
                || digit(text, end) || separator(text, end) && digit(text, end + 1);
    }

    private static Value moneyIn(String span, boolean last, String dialect) {
        List<Value> chosen = new ArrayList<>();
        Value best = null;
        for (Ari.MoneyPattern p : MONEY) {
            Matcher m = Pattern.compile(p.re()).matcher(span);
            while (m.find()) {
                int a = m.start();
                int b = m.end();
                if (chosen.stream().anyMatch(v -> a < v.end && v.start < b)) {
                    continue;
                }
                int digit = a;
                while (digit < b && !digit(span, digit)) {
                    digit++;
                }
                String digits = m.group(1);
                if (partial(span, digit, digit + digits.length())) {
                    continue;
                }
                boolean negative = dialect.equals("statement") && !p.sense().isEmpty()
                        ? p.sense().equals("debit") : p.neg();
                GbNumber value = amount(digits, negative);
                if (value != null) {
                    Value got = new Value(value, "", a, b);
                    chosen.add(got);
                    if (best == null || (last ? a > best.start : a < best.start)) {
                        best = got;
                    }
                }
            }
        }
        return best;
    }

    private static Value numberIn(String text, boolean last, boolean decimal) {
        Matcher m = (decimal ? DECIMAL : INTEGER).matcher(text);
        int start = -1;
        int end = 0;
        while (m.find()) {
            if (!partial(text, m.start(), m.end())) {
                start = m.start();
                end = m.end();
                if (!last) {
                    break;
                }
            }
        }
        if (start < 0) {
            return decimal ? numberIn(text, last, false) : null;
        }
        String raw = text.substring(start, end);
        boolean negative = raw.startsWith("-");
        GbNumber value = decimal ? amount(negative ? raw.substring(1) : raw, negative)
                : GbNumber.parse(raw.replace(",", "").replace(".", ""));
        return value == null ? null : new Value(value, "", start, end);
    }

    private static Value missing(String why) {
        return new Value(UNKNOWN, why, 0, 0);
    }

    private static GbDateTime typedDate(String iso) {
        return GbDateTime.date(LocalDate.parse(iso), GbDateTime.Precision.DAY);
    }

    private static Value date(String text, String dialect) {
        for (Ari.DatePattern p : DATES) {
            Matcher m = Ari.match(p.re(), text);
            if (m == null) {
                continue;
            }
            String a = m.group(1);
            String b = m.group(2);
            String y = m.group(3);
            if (p.kind().equals("iso")) {
                return new Value(a + "-" + b + "-" + y, "", m.start(), m.end());
            }
            int month;
            int day;
            if (p.needsDialect()) {
                int first = Integer.parseInt(a);
                int second = Integer.parseInt(b);
                if (dialect.equals("dmy") || !dialect.equals("mdy") && first > 12) {
                    day = first;
                    month = second;
                } else if (dialect.equals("mdy") || second > 12) {
                    day = second;
                    month = first;
                } else {
                    return new Value(UNKNOWN, "ambiguous-date", m.start(), m.end());
                }
            } else {
                boolean dmy = p.kind().equals("dmy_name");
                month = MONTHS.indexOf((dmy ? b : a).toUpperCase(Locale.ROOT)) + 1;
                if (month == 0) {
                    return new Value(UNKNOWN, "unknown-month-name", m.start(), m.end());
                }
                day = Integer.parseInt(dmy ? a : b);
            }
            try {
                return new Value(LocalDate.of(Integer.parseInt(y), month, day).toString(), "", m.start(), m.end());
            } catch (DateTimeException e) {
                return new Value(UNKNOWN, "invalid-date", m.start(), m.end());
            }
        }
        return missing("no-date-found");
    }

    private static Value shortDate(String text, String dialect, String century) {
        for (Pattern p : SHORT) {
            Matcher m = p.matcher(text);
            if (m.find()) {
                if (century == null) {
                    return new Value(UNKNOWN, "two-digit-year", m.start(), m.end());
                }
                String sep = m.group(2);
                Value result = date(m.group(1) + sep + m.group(3) + sep + century + m.group(4), dialect);
                return new Value(result.value, result.why, m.start(), m.end());
            }
        }
        return missing("no-date-found");
    }
}
