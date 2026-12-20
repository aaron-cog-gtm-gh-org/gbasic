package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

final class XlsxFormatUtil {
    enum FormatClass {
        NUMBER, DATE, DATETIME, TIME, DURATION, PERCENT
    }

    private static final LocalDate EPOCH_1900 = LocalDate.of(1899, 12, 30);
    private static final LocalDate EPOCH_1904 = LocalDate.of(1904, 1, 1);
    private static final BigDecimal BD_MAX_SAFE_INT = BigDecimal.valueOf(9007199254740992L);
    private static final BigDecimal BD_MIN_SAFE_INT = BigDecimal.valueOf(-9007199254740992L);

    private XlsxFormatUtil() {}

    static String builtinFormat(int id) {
        return switch (id) {
            case 0 -> "General";
            case 1 -> "0";
            case 2 -> "0.00";
            case 3 -> "#,##0";
            case 4 -> "#,##0.00";
            case 9 -> "0%";
            case 10 -> "0.00%";
            case 11 -> "0.00E+00";
            case 12 -> "# ?/?";
            case 13 -> "# ??/??";
            case 14 -> "mm-dd-yy";
            case 15 -> "d-mmm-yy";
            case 16 -> "d-mmm";
            case 17 -> "mmm-yy";
            case 18 -> "h:mm AM/PM";
            case 19 -> "h:mm:ss AM/PM";
            case 20 -> "h:mm";
            case 21 -> "h:mm:ss";
            case 22 -> "m/d/yy h:mm";
            case 37 -> "#,##0 ;(#,##0)";
            case 38 -> "#,##0 ;[Red](#,##0)";
            case 39 -> "#,##0.00;(#,##0.00)";
            case 40 -> "#,##0.00;[Red](#,##0.00)";
            case 45 -> "mm:ss";
            case 46 -> "[h]:mm:ss";
            case 47 -> "mmss.0";
            case 48 -> "##0.0E+0";
            case 49 -> "@";
            default -> ((id >= 27 && id <= 36) || (id >= 50 && id <= 58)) ? "yyyy-mm-dd" : null;
        };
    }

    static FormatClass classifyFormat(String code) {
        if (code == null || code.equalsIgnoreCase("General")) {
            return FormatClass.NUMBER;
        }
        boolean date = false;
        boolean time = false;
        boolean elapsed = false;
        boolean percent = false;
        char last = 0;
        int n = code.length();
        for (int i = 0; i < n; i++) {
            char ch = code.charAt(i);
            if (ch == ';') {
                break;
            }
            if (ch == '"') {
                i++;
                while (i < n && code.charAt(i) != '"') {
                    i++;
                }
                continue;
            }
            if (ch == '\\' || ch == '_' || ch == '*') {
                i++;
                continue;
            }
            if (ch == '[') {
                int j = i + 1;
                while (j < n && code.charAt(j) != ']') {
                    j++;
                }
                int len = j - i - 1;
                boolean allHms = len > 0;
                for (int k = i + 1; k < j; k++) {
                    char c = Character.toLowerCase(code.charAt(k));
                    if (c != 'h' && c != 'm' && c != 's') {
                        allHms = false;
                        break;
                    }
                }
                if (allHms) {
                    elapsed = true;
                }
                i = j;
                continue;
            }
            if (ch == '%') {
                percent = true;
                continue;
            }
            if ((ch == 'A' || ch == 'a') && code.regionMatches(true, i, "am/pm", 0, 5)) {
                time = true;
                i += 4;
                continue;
            }
            if ((ch == 'A' || ch == 'a') && code.regionMatches(true, i, "a/p", 0, 3)) {
                time = true;
                i += 2;
                continue;
            }
            char c = Character.toLowerCase(ch);
            if (c == 'y' || c == 'd') {
                date = true;
                last = c;
                continue;
            }
            if (c == 'h' || c == 's') {
                time = true;
                last = c;
                continue;
            }
            if (c == 'm') {
                int j = i;
                while (j < n && Character.toLowerCase(code.charAt(j)) == 'm') {
                    j++;
                }
                int k = j;
                while (k < n && (code.charAt(k) == ':' || code.charAt(k) == '.' || code.charAt(k) == ' ')) {
                    k++;
                }
                boolean beforeS = k < n && Character.toLowerCase(code.charAt(k)) == 's';
                if ((last == 'h' || beforeS) && (j - i) <= 2) {
                    time = true;
                } else {
                    date = true;
                }
                last = 'm';
                i = j - 1;
            }
        }
        if (elapsed) {
            return FormatClass.DURATION;
        }
        if (date && time) {
            return FormatClass.DATETIME;
        }
        if (date) {
            return FormatClass.DATE;
        }
        if (time) {
            return FormatClass.TIME;
        }
        if (percent) {
            return FormatClass.PERCENT;
        }
        return FormatClass.NUMBER;
    }

    static boolean isCurrencyFormat(String code) {
        if (code == null || code.isEmpty() || code.equalsIgnoreCase("General")) {
            return false;
        }
        int n = code.length();
        for (int i = 0; i < n; i++) {
            char ch = code.charAt(i);
            if (ch == ';') {
                break;
            }
            if (ch == '\\' || ch == '_' || ch == '*') {
                i++;
                continue;
            }
            if (ch == '"') {
                int j = i + 1;
                while (j < n && code.charAt(j) != '"') {
                    j++;
                }
                String literal = code.substring(i + 1, j).trim();
                if (literal.length() == 1 && "$€£¥¤".contains(literal)) {
                    return true;
                }
                if (literal.length() >= 2 && literal.length() <= 6) {
                    boolean allUpper = true;
                    for (int k = 0; k < literal.length(); k++) {
                        char c = literal.charAt(k);
                        if (c < 'A' || c > 'Z') {
                            allUpper = false;
                            break;
                        }
                    }
                    if (allUpper) {
                        return true;
                    }
                }
                i = j;
                continue;
            }
            if (ch == '[') {
                int j = i + 1;
                while (j < n && code.charAt(j) != ']') {
                    j++;
                }
                if (i + 1 < j && code.charAt(i + 1) == '$') {
                    return true;
                }
                i = j;
                continue;
            }
            if (ch == '$' || ch == '€' || ch == '£' || ch == '¥') {
                return true;
            }
        }
        return false;
    }

    static boolean isBuiltinCurrency(String formatId) {
        return switch (formatId) {
            case "5", "6", "7", "8", "42", "44" -> true;
            default -> false;
        };
    }

    static LocalDate serialToLocalDate(BigDecimal serial, boolean date1904) {
        return serialToLocalDate(serial.setScale(0, java.math.RoundingMode.FLOOR).longValueExact(), date1904);
    }

    private static LocalDate serialToLocalDate(long days, boolean date1904) {
        if (date1904) {
            if (days < 0) {
                return null;
            }
            return EPOCH_1904.plusDays(days);
        }
        if (days < 1 || days == 60) {
            return null;
        }
        if (days < 60) {
            return LocalDate.of(1899, 12, 31).plusDays(days);
        }
        return EPOCH_1900.plusDays(days);
    }

    static long localDateToSerial(LocalDate date, boolean date1904) {
        if (date1904) {
            return ChronoUnit.DAYS.between(EPOCH_1904, date);
        }
        long days = ChronoUnit.DAYS.between(EPOCH_1900, date);
        if (date.isBefore(LocalDate.of(1900, 3, 1))) {
            days -= 1;
        }
        return days;
    }

    static Object normalizeNumeric(double d) {
        if (Double.isFinite(d) && d == Math.rint(d) && Math.abs(d) <= 9007199254740992.0) {
            return (long) d;
        }
        return d;
    }

    static BigDecimal tryParseDecimal(String s) {
        if (s == null) {
            return null;
        }
        String trimmed = s.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String formatDecimal(BigDecimal bd) {
        if (bd.signum() == 0) {
            return "0";
        }
        return bd.stripTrailingZeros().toPlainString();
    }

    static Object normalizeNumeric(BigDecimal bd) {
        if (bd.signum() == 0) {
            return 0L;
        }
        BigDecimal norm = bd.stripTrailingZeros();
        if (norm.scale() <= 0
                && norm.compareTo(BD_MIN_SAFE_INT) >= 0
                && norm.compareTo(BD_MAX_SAFE_INT) <= 0) {
            return norm.longValueExact();
        }
        double d = norm.doubleValue();
        if (Double.isFinite(d) && new BigDecimal(Double.toString(d)).compareTo(norm) == 0) {
            return d;
        }
        return norm;
    }

    static boolean checkNumAgrees(BigDecimal a, BigDecimal b) {
        BigDecimal tolerance = new BigDecimal("1e-9");
        BigDecimal scale = a.abs().max(b.abs()).max(BigDecimal.ONE);
        return a.subtract(b).abs().compareTo(scale.multiply(tolerance)) <= 0;
    }

    static int[] parseCellRef(String ref) {
        if (ref == null || ref.isEmpty()) {
            return null;
        }
        int i = 0;
        int n = ref.length();
        if (ref.charAt(i) == '$') {
            i++;
        }
        int col = 0;
        int colDigits = 0;
        while (i < n && Character.isLetter(ref.charAt(i))) {
            char c = Character.toUpperCase(ref.charAt(i));
            if (c < 'A' || c > 'Z') {
                return null;
            }
            col = col * 26 + (c - 'A' + 1);
            colDigits++;
            i++;
        }
        if (colDigits == 0) {
            return null;
        }
        if (i < n && ref.charAt(i) == '$') {
            i++;
        }
        int row = 0;
        int rowDigits = 0;
        while (i < n && Character.isDigit(ref.charAt(i))) {
            row = row * 10 + (ref.charAt(i) - '0');
            rowDigits++;
            i++;
        }
        if (rowDigits == 0 || i != n || row <= 0) {
            return null;
        }
        return new int[]{col - 1, row};
    }

    static String formatCellRef(int col0, int row1) {
        StringBuilder colName = new StringBuilder();
        int c = col0 + 1;
        while (c > 0) {
            int rem = (c - 1) % 26;
            colName.append((char) ('A' + rem));
            c = (c - 1) / 26;
        }
        return colName.reverse().append(row1).toString();
    }

    static int parseColLetters(String s) {
        int col = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i));
            if (c < 'A' || c > 'Z') {
                return -1;
            }
            col = col * 26 + (c - 'A' + 1);
        }
        return col - 1;
    }
}
