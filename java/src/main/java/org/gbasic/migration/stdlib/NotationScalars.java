package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;

final class NotationScalars {
    private static final String DIGITS = "[0-9]+";
    private static final String DECIMAL = "(?:" + DIGITS + "(?:\\.[0-9]*)?|\\." + DIGITS + ")";
    private static final Pattern DECIMAL_NUMBER = Pattern.compile("[+-]?" + DECIMAL + "(?:[eE][+-]?" + DIGITS + ")?");
    private static final Pattern HEX_NUMBER = Pattern.compile("[+-]?0[xX](?:[0-9a-fA-F]+(?:\\.[0-9a-fA-F]*)?"
            + "|\\.[0-9a-fA-F]+)([pP][+-]?[0-9]+)?");
    private static final Pattern NONFINITE = Pattern.compile("[+-]?(?:inf(?:inity)?|nan(?:\\([a-z0-9_]*\\))?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CLOCK = Pattern.compile("([0-9]{2})(?::([0-9]{2})(?::([0-9]{2}))?)?");
    private static final Pattern DATE = Pattern.compile("([0-9]{4})(?:-([0-9]{2})(?:-([0-9]{2})"
            + "(?: ([0-9]{2})(?::([0-9]{2})(?::([0-9]{2}))?)?)?)?)?");
    private static final Pattern FRACTION = Pattern.compile(":[0-9]{2}:[0-9]{2}([.,]([0-9]+))");
    private static final Pattern OFFSET = Pattern.compile("([+-])([0-9]{2})(?::?([0-9]{2}))?");
    private static final Precision[] PRECISIONS = Precision.values();
    private static final Map<String, Money.Unit> ISO_CURRENCIES = isoCurrencies();

    private NotationScalars() {}

    static Object apply(String tag, String text, Map<String, Notation.RegisteredCurrency> currencies,
                        Consumer<Notation.Warning> warning) {
        return switch (tag) {
            case "date", "datetime", "time" -> datetime(tag, cString(text), warning);
            case "file" -> new Notation.FileRef(text);
            case "dir" -> new Notation.DirRef(text);
            case "duration" -> duration(text);
            default -> {
                if (textLength(tag) == 3 && tag.equals(tag.toUpperCase(Locale.ROOT))) {
                    yield money(cString(tag), cString(text), currencies);
                }
                throw new IllegalArgumentException("unknown type tag '" + tag + "'");
            }
        };
    }

    static void checkPath(String tag, String path) {
        if (path.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(tag + " modifier: a path cannot contain an interior NUL byte");
        }
    }

    private static String cString(String value) {
        int nul = value.indexOf('\0');
        return nul < 0 ? value : value.substring(0, nul);
    }

    private static int textLength(String text) {
        return text.codePointCount(0, text.length());
    }

    private static boolean cSpace(char c) {
        return c == ' ' || c >= '\t' && c <= '\r';
    }

    static GbNumber number(String text) {
        String value = cString(text);
        int start = 0;
        while (start < value.length() && cSpace(value.charAt(start))) start++;
        String digits = value.substring(start);
        if (DECIMAL_NUMBER.matcher(digits).matches()) {
            if (start != 0) return GbNumber.inexact(Double.parseDouble(digits));
            if (digits.indexOf('.') >= 0 && digits.indexOf('e') < 0 && digits.indexOf('E') < 0) {
                return exactDecimal(digits);
            }
            return GbNumber.parse(digits);
        }
        var hex = HEX_NUMBER.matcher(digits);
        if (hex.matches()) {
            return GbNumber.inexact(Double.parseDouble(hex.group(1) == null ? digits + "p0" : digits));
        }
        if (NONFINITE.matcher(digits).matches()) {
            boolean negative = digits.charAt(0) == '-';
            if (digits.regionMatches(true, digits.charAt(0) == '+' || negative ? 1 : 0, "inf", 0, 3)) {
                return GbNumber.inexact(negative ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);
            }
            return nan(negative);
        }
        throw new IllegalArgumentException("number conversion failed: invalid numeric string");
    }

    private static GbNumber nan(boolean negative) {
        return GbNumber.inexact(Math.copySign(Double.NaN, negative ? -1 : 1));
    }

    private static GbNumber exactDecimal(String digits) {
        long mantissa = 0;
        int scale = 0;
        boolean fraction = false;
        for (int i = digits.charAt(0) == '+' || digits.charAt(0) == '-' ? 1 : 0; i < digits.length(); i++) {
            char c = digits.charAt(i);
            if (c == '.') {
                fraction = true;
                continue;
            }
            int digit = c - '0';
            if (mantissa > (Long.MAX_VALUE - digit) / 10) {
                if (fraction && digit == 0) continue;
                return GbNumber.inexact(Double.parseDouble(digits));
            }
            mantissa = mantissa * 10 + digit;
            if (fraction) scale++;
        }
        if (mantissa == 0) return GbNumber.inexact(Double.parseDouble(digits));
        if (digits.charAt(0) == '-') mantissa = -mantissa;
        String canonical = BigDecimal.valueOf(mantissa, scale).stripTrailingZeros().toPlainString();
        return GbNumber.parse(canonical.indexOf('.') < 0 ? canonical + "." : canonical);
    }

    static int codepoint(String digits) {
        double value = number("0x" + digits).doubleValue();
        if (value != Math.floor(value)) throw new IllegalArgumentException("chr: code must be an integer");
        if (value < 0 || value > 0x10ffff) {
            throw new IllegalArgumentException("chr: codepoint must be between 0 and 0x10FFFF");
        }
        if (value >= 0xd800 && value <= 0xdfff) {
            throw new IllegalArgumentException("chr: surrogate codepoints (0xD800..0xDFFF) are not valid");
        }
        return (int) value;
    }

    private static GbDateTime datetime(String tag, String text, Consumer<Notation.Warning> warning) {
        boolean clock = tag.equals("time");
        String noun = tag.equals("datetime") ? "date-time" : tag;
        var badShape = new IllegalArgumentException(tag + " modifier expects an ISO-like " + noun + " string");
        String normalized = text;
        boolean dropped = false;
        var fraction = FRACTION.matcher(text);
        if (!tag.equals("date") && fraction.find()) {
            String cut = text.substring(0, fraction.start(1)) + text.substring(fraction.end(1));
            if (cut.length() < 96) {
                dropped = fraction.group(2).chars().anyMatch(c -> c != '0');
                normalized = cut;
            }
        }
        int offset = 0;
        if (!clock) {
            if (normalized.length() >= 64) throw badShape;
            if (normalized.length() > 10 && (normalized.charAt(10) == 'T' || normalized.charAt(10) == ' ')) {
                normalized = normalized.substring(0, 10) + " " + normalized.substring(11);
                int end = normalized.length() - 1;
                if (end > 10 && (normalized.charAt(end) == 'Z' || normalized.charAt(end) == 'z')) {
                    normalized = normalized.substring(0, end);
                } else {
                    int sign = Math.max(normalized.lastIndexOf('+'), normalized.lastIndexOf('-'));
                    if (sign > 10) {
                        var zone = OFFSET.matcher(normalized.substring(sign));
                        if (!zone.matches()) throw badShape;
                        int h = Integer.parseInt(zone.group(2));
                        int m = zone.group(3) == null ? 0 : Integer.parseInt(zone.group(3));
                        if (h > 23 || m > 59) throw badShape;
                        offset = (h * 3600 + m * 60) * (zone.group(1).equals("-") ? -1 : 1);
                        normalized = normalized.substring(0, sign);
                    }
                }
            }
        }
        var fields = (clock ? CLOCK : DATE).matcher(normalized);
        if (!fields.matches()) throw badShape;
        int[] parts = {1970, 1, 1, 0, 0, 0};
        int last = clock ? 3 : 0;
        for (int i = 1; i <= fields.groupCount() && fields.group(i) != null; i++) {
            last = (clock ? 3 : 0) + i - 1;
            parts[last] = Integer.parseInt(fields.group(i));
        }
        String why = dateFault(parts);
        String subject = text.substring(0, Math.min(text.length(), 48));
        if (why != null) throw new IllegalArgumentException("`" + subject + "` is not a real " + noun + " -- " + why);
        if (dropped) warning.accept(new Notation.Warning(2123, "`{" + tag + "}`: " + subject
                + " has a fraction of a second, which a gBASIC " + tag + " does not hold; it was dropped"));
        LocalTime time = LocalTime.of(parts[3], parts[4], parts[5]);
        if (clock) return GbDateTime.time(time, PRECISIONS[last]);
        var date = LocalDate.of(parts[0], parts[1], parts[2]).atTime(time).minusSeconds(offset);
        return new GbDateTime(date, tag.equals("datetime") ? Precision.SECOND : PRECISIONS[last], false);
    }

    private static String dateFault(int[] parts) {
        int year = parts[0], month = parts[1], day = parts[2];
        if (month < 1 || month > 12) return "a month is 1 to 12, not " + month;
        if (day < 1) return "a day of the month is 1 or more, not " + day;
        int limit = YearMonth.of(year, month).lengthOfMonth();
        if (day > limit) {
            if (month == 2 && day == 29) return year + " was not a leap year, so February " + year + " has 28 days";
            return Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + year + " has " + limit + " days";
        }
        if (parts[3] > 23) return "an hour is 0 to 23, not " + parts[3];
        if (parts[4] > 59) return "a minute is 0 to 59, not " + parts[4];
        if (parts[5] > 59) return "a second is 0 to 59, not " + parts[5];
        return null;
    }

    private static GbDuration duration(String text) {
        int start = 0, end = text.length();
        while (start < end && cSpace(text.charAt(start))) start++;
        while (end > start && cSpace(text.charAt(end - 1))) end--;
        String[] parts = text.substring(start, end).split(" ", -1);
        GbDuration total = fromTotals(0, 0);
        for (int i = 0; i + 1 < parts.length; i += 2) {
            double count = number(parts[i]).doubleValue();
            int factor = switch (parts[i + 1]) {
                case "second", "seconds" -> 1;
                case "minute", "minutes" -> 60;
                case "hour", "hours" -> 3600;
                case "day", "days" -> 86400;
                default -> throw new IllegalArgumentException("unknown duration unit '" + parts[i + 1] + "'");
            };
            double seconds = count * factor;
            long rounded = nativeRound(seconds);
            if (Math.abs(seconds - rounded) > 1e-9 * Math.max(1, Math.abs(seconds))) {
                String[] printed = String.format(Locale.ROOT, "%.10g", seconds).split("e", -1);
                String formatted = new BigDecimal(printed[0]).stripTrailingZeros().toPlainString()
                        + (printed.length == 2 ? "e" + printed[1] : "");
                throw new IllegalArgumentException("that duration would be " + formatted
                        + " seconds, and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n)");
            }
            GbDuration part = fromTotals(nativeRound(count * 0), rounded);
            total = fromTotals((long) total.years() * 12 + total.months() + (long) part.years() * 12 + part.months(),
                    fixedSeconds(total) + fixedSeconds(part));
        }
        return total;
    }

    private static long fixedSeconds(GbDuration duration) {
        return 86400L * duration.days() + 3600L * duration.hours() + 60L * duration.minutes() + duration.seconds();
    }

    private static long nativeRound(double value) {
        if (Double.isNaN(value) || value >= 0x1p63 || value < -0x1p63) return Long.MIN_VALUE;
        return (long) Math.copySign(Math.floor(Math.abs(value)) + (Math.abs(value) % 1 >= 0.5 ? 1 : 0), value);
    }

    private static GbDuration fromTotals(long months, long seconds) {
        return new GbDuration((int) (months / 12), (int) (months % 12), 0, (int) (seconds / 86400),
                (int) (seconds % 86400 / 3600), (int) (seconds % 3600 / 60), (int) (seconds % 60));
    }

    // src/currency_table.h:19-198
    private static Map<String, Money.Unit> isoCurrencies() {
        String[] byMinorDigits = {
            "BIF CLP DJF GNF ISK JPY KMF KRW PYG RWF UGX UYI VND VUV XAF XAG XAU XBA XBB XBC XBD XDR XOF XPD "
                + "XPF XPT XSU XTS XUA XXX",
            "",
            "AED AFN ALL AMD AOA ARS AUD AWG AZN BAM BBD BDT BMD BND BOB BOV BRL BSD BTN BWP BYN BZD CAD CDF CHE "
                + "CHF CHW CNY COP COU CRC CUP CVE CZK DKK DOP DZD EGP ERN ETB EUR FJD FKP GBP GEL GHS GIP GMD GTQ "
                + "GYD HKD HNL HTG HUF IDR ILS INR IRR JMD KES KGS KHR KPW KYD KZT LAK LBP LKR LRD LSL MAD MDL "
                + "MGA MKD MMK MNT MOP MRU MUR MVR MWK MXN MXV MYR MZN NAD NGN NIO NOK NPR NZD PAB PEN PGK PHP "
                + "PKR PLN QAR RON RSD RUB SAR SBD SCR SDG SEK SGD SHP SLE SOS SRD SSP STN SVC SYP SZL THB TJS "
                + "TMT TOP TRY TTD TWD TZS UAH USD USN UYU UZS VED VES WST XAD XCD XCG YER ZAR ZMW ZWG",
            "BHD IQD JOD KWD LYD OMR TND",
            "CLF UYW"
        };
        Map<String, Money.Unit> units = new HashMap<>();
        for (int i = 0; i < byMinorDigits.length; i++) {
            if (!byMinorDigits[i].isEmpty()) for (String code : byMinorDigits[i].split(" ")) {
                units.put(code, new Money.Unit(code, i));
            }
        }
        return Map.copyOf(units);
    }

    private static Money money(String code, String text, Map<String, Notation.RegisteredCurrency> currencies) {
        Notation.RegisteredCurrency registered = currencies.get(code);
        Money.Unit unit = registered == null ? ISO_CURRENCIES.get(code) : registered.unit();
        if (unit == null) throw new IllegalArgumentException("money.of: " + code + " is not a known currency");
        if (registered != null && registered.historical()) {
            throw new IllegalArgumentException("money.of: " + code + " is historical; new values are refused");
        }
        int i = 0;
        while (i < text.length() && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) i++;
        boolean negativeAmount = i < text.length() && text.charAt(i) == '-';
        if (i < text.length() && (text.charAt(i) == '+' || negativeAmount)) i++;
        boolean point = false, hasDigit = false;
        boolean droppedNonzero = false;
        StringBuilder significant = new StringBuilder(40);
        int places = 0;
        while (i < text.length()) {
            char c = text.charAt(i++);
            if (c == '.') {
                if (point) throw new IllegalArgumentException("money text has more than one decimal point");
                point = true;
            } else if (digit(c)) {
                hasDigit = true;
                if (point) places++;
                if (significant.isEmpty() && c == '0') continue;
                if (significant.length() < 40) significant.append(c);
                else {
                    droppedNonzero |= c != '0';
                    if (!point) places--;
                }
            } else {
                i--;
                break;
            }
        }
        if (!hasDigit) throw new IllegalArgumentException("money text is not a number");
        int exponent = 0;
        if (i < text.length() && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
            i++;
            boolean negative = i < text.length() && text.charAt(i) == '-';
            if (i < text.length() && (text.charAt(i) == '+' || negative)) i++;
            if (i == text.length() || !digit(text.charAt(i))) {
                throw new IllegalArgumentException("money text has a malformed exponent");
            }
            while (i < text.length() && digit(text.charAt(i))) {
                if (exponent < 100000) exponent = exponent * 10 + text.charAt(i) - '0';
                i++;
            }
            if (negative) exponent = -exponent;
        }
        while (i < text.length() && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) i++;
        if (i != text.length()) throw new IllegalArgumentException("money text has trailing characters");
        if (significant.isEmpty()) return new Money(unit, 0);
        int keep = significant.length() + unit.minorDigits() + 4 - places + exponent;
        if (keep > 19) throw new IllegalArgumentException("money value is out of range");
        long units = 0;
        if (keep > 0) {
            String stored = significant.substring(0, Math.min(keep, significant.length()))
                    + "0".repeat(Math.max(0, keep - significant.length()));
            try {
                units = Long.parseLong(negativeAmount ? "-" + stored : stored);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("money value is out of range");
            }
        }
        if (keep <= 0 || keep < significant.length()
                && (droppedNonzero || significant.substring(keep).chars().anyMatch(c -> c != '0'))) {
            throw new IllegalArgumentException("money text has more decimal places than the currency can store");
        }
        return new Money(unit, units);
    }

    private static boolean digit(char c) {
        return c >= '0' && c <= '9';
    }
}
