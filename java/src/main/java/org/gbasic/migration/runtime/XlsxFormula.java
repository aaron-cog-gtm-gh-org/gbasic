package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class XlsxFormula {
    private static final MathContext DIVISION = MathContext.DECIMAL128;
    private static final BigDecimal SECONDS_PER_DAY = BigDecimal.valueOf(86400);
    private static final int MAX_ROUND_PLACES = 10_000;
    private static final BigDecimal PI = new BigDecimal("3.141592653589793238462643383279503");
    static final Pattern ADDRESS = Pattern.compile("(\\$?)([A-Z]{1,3})(\\$?)([1-9][0-9]{0,6})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TOKEN = Pattern.compile(
            "\"(?:[^\"]|\"\")*\"|'(?:[^']|'')*'|(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[Ee][+-]?\\d+)?"
                    + "|[A-Za-z_$][A-Za-z0-9_.$]*|<=|>=|<>|[+*/^%&(),:!<>=-]");

    record Ref(int column, int row) {
        static Ref parse(String text) {
            Matcher m = ADDRESS.matcher(text);
            if (!m.matches()) throw failure("#REF!");
            int col = 0;
            for (char c : m.group(2).toUpperCase(Locale.ROOT).toCharArray()) col = col * 26 + c - 'A' + 1;
            int row = Integer.parseInt(m.group(4));
            if (col > 16_384 || row > 1_048_576) throw failure("#REF!");
            return new Ref(col, row);
        }

        String columnName() {
            var name = new StringBuilder();
            for (int c = column; c > 0; c = (c - 1) / 26) name.append((char) ('A' + (c - 1) % 26));
            return name.reverse().toString();
        }

        String name() {
            return columnName() + row;
        }
    }

    static final class Failure extends RuntimeException {
        final String blockedBy;

        Failure(String message, String blockedBy) {
            super(message, null, false, false);
            this.blockedBy = blockedBy;
        }
    }

    interface Cells {
        Object read(String sheet, Ref ref);
    }

    private interface Expr {
        Object evaluate(Cells cells);
    }

    private final List<String> tokens = new ArrayList<>();
    private final String sheet;
    private int position;

    private XlsxFormula(String formula, String sheet) {
        this.sheet = sheet;
        Matcher matcher = TOKEN.matcher(formula);
        int previous = 0;
        while (matcher.find()) {
            if (!formula.substring(previous, matcher.start()).isBlank() || tokens.size() >= 512) {
                throw failure("#VALUE!");
            }
            tokens.add(matcher.group());
            previous = matcher.end();
        }
        if (!formula.substring(previous).isBlank()) throw failure("#VALUE!");
    }

    static Object evaluate(String formula, String sheet, Cells cells) {
        var parser = new XlsxFormula(formula, sheet);
        Expr expression = parser.expression(1);
        if (!parser.peek().isEmpty()) throw failure("#VALUE!");
        return expression.evaluate(cells);
    }

    static String translate(String formula, Ref source, Ref target) {
        Matcher matcher = TOKEN.matcher(formula);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group();
            Matcher address = ADDRESS.matcher(token);
            boolean followingQualifier = formula.substring(matcher.end()).stripLeading().startsWith("!");
            boolean function = formula.substring(matcher.end()).stripLeading().startsWith("(");
            if (address.matches() && !followingQualifier && !function) {
                Ref cell = Ref.parse(token);
                int col = cell.column + (address.group(1).isEmpty() ? target.column - source.column : 0);
                int row = cell.row + (address.group(3).isEmpty() ? target.row - source.row : 0);
                token = col < 1 || col > 16_384 || row < 1 || row > 1_048_576
                        ? "#REF!" : address.group(1) + new Ref(col, row).columnName() + address.group(3) + row;
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(token));
        }
        return matcher.appendTail(result).toString();
    }

    private String peek() {
        return position < tokens.size() ? tokens.get(position) : "";
    }

    private String pop() {
        String token = peek();
        if (token.isEmpty()) throw failure("#VALUE!");
        position++;
        return token;
    }

    private boolean consume(String token) {
        if (!peek().equals(token)) return false;
        position++;
        return true;
    }

    private void expect(String token) {
        if (!consume(token)) throw failure("#VALUE!");
    }

    private Expr expression(int minimum) {
        Expr left = primary();
        while (consume("%")) {
            Expr base = left;
            left = cells -> decimal(number(base.evaluate(cells)).movePointLeft(2));
        }
        while (precedence(peek()) >= minimum) {
            String operator = pop();
            Expr first = left;
            Expr right = expression(precedence(operator) + 1);
            left = cells -> binary(operator, first.evaluate(cells), right.evaluate(cells));
        }
        return left;
    }

    private static int precedence(String token) {
        return switch (token) {
            case "=", "<>", "<", "<=", ">", ">=" -> 1;
            case "&" -> 2;
            case "+", "-" -> 3;
            case "*", "/" -> 4;
            case "^" -> 5;
            default -> 0;
        };
    }

    private Expr primary() {
        String token = pop();
        if (token.equals("(")) {
            Expr inner = expression(1);
            expect(")");
            return inner;
        }
        if (token.equals("-") || token.equals("+")) {
            Expr inner = primary();
            return cells -> token.equals("-") ? number(inner.evaluate(cells)).negate() : number(inner.evaluate(cells));
        }
        if (token.startsWith("\"")) {
            String text = unquote(token, "\"");
            return cells -> text;
        }
        if (Character.isDigit(token.charAt(0)) || token.charAt(0) == '.') {
            BigDecimal number = parseDecimal(token);
            return cells -> number;
        }
        if (consume("(")) {
            var args = new ArrayList<Expr>();
            if (!consume(")")) {
                do {
                    args.add(expression(1));
                } while (consume(","));
                expect(")");
            }
            String name = token.toUpperCase(Locale.ROOT).replaceFirst("^_XLFN\\.", "");
            return cells -> call(name, args, cells);
        }
        if (token.equalsIgnoreCase("TRUE") || token.equalsIgnoreCase("FALSE")) {
            return cells -> Boolean.valueOf(token);
        }
        if (consume("!")) {
            String explicit = token.startsWith("'") ? unquote(token, "'") : token;
            return reference(explicit, pop());
        }
        return reference(sheet, token);
    }

    private Expr reference(String owner, String token) {
        Ref first = Ref.parse(token);
        if (!consume(":")) return cells -> cells.read(owner, first);
        Ref last = Ref.parse(pop());
        return cells -> {
            int r0 = Math.min(first.row, last.row), r1 = Math.max(first.row, last.row);
            int c0 = Math.min(first.column, last.column), c1 = Math.max(first.column, last.column);
            if ((long) (r1 - r0 + 1) * (c1 - c0 + 1) > 1_000_000) throw failure("#VALUE!");
            List<Object> range = new ArrayList<>();
            for (int row = r0; row <= r1; row++) {
                for (int col = c0; col <= c1; col++) range.add(cells.read(owner, new Ref(col, row)));
            }
            return range;
        };
    }

    private static String unquote(String token, String quote) {
        return token.substring(1, token.length() - 1).replace(quote + quote, quote);
    }

    private static Object binary(String op, Object a, Object b) {
        if (op.equals("&")) return text(a) + text(b);
        if (precedence(op) == 1) {
            int comparison = a instanceof String x && b instanceof String y
                    ? x.compareToIgnoreCase(y) : number(a).compareTo(number(b));
            return switch (op) {
                case "=" -> comparison == 0;
                case "<>" -> comparison != 0;
                case "<" -> comparison < 0;
                case "<=" -> comparison <= 0;
                case ">" -> comparison > 0;
                default -> comparison >= 0;
            };
        }
        BigDecimal x = number(a), y = number(b);
        return switch (op) {
            case "+" -> decimal(x.add(y));
            case "-" -> decimal(x.subtract(y));
            case "*" -> decimal(x.multiply(y));
            case "/" -> divide(x, y);
            default -> power(x, y);
        };
    }

    private static Object call(String name, List<Expr> expr, Cells cells) {
        if (name.equals("IFERROR")) {
            if (expr.size() != 2) throw failure("#VALUE!");
            try {
                return expr.get(0).evaluate(cells);
            } catch (Failure error) {
                if (!error.blockedBy.isEmpty()) throw error;
                return expr.get(1).evaluate(cells);
            }
        }
        if (name.equals("IF")) {
            if (expr.size() != 3) throw failure("#VALUE!");
            return expr.get(number(expr.get(0).evaluate(cells)).signum() == 0 ? 2 : 1).evaluate(cells);
        }
        List<Object> a = expr.stream().map(arg -> arg.evaluate(cells)).toList();
        try {
            return switch (name) {
                case "LEN" -> BigDecimal.valueOf(text(a.get(0)).length());
                case "LEFT", "RIGHT", "MID" -> slice(name, a);
                case "FIND", "SEARCH" -> find(a, name.equals("SEARCH"));
                case "TRIM" -> text(a.get(0)).replaceAll(" +", " ").replaceAll("^ | $", "");
                case "SUBSTITUTE" -> substitute(a);
                case "REPLACE" -> replace(a);
                case "REPT" -> repeat(a);
                case "UPPER" -> text(a.get(0)).toUpperCase(Locale.ROOT);
                case "LOWER" -> text(a.get(0)).toLowerCase(Locale.ROOT);
                case "PROPER" -> proper(text(a.get(0)));
                case "EXACT" -> text(a.get(0)).equals(text(a.get(1)));
                case "CHAR" -> character(integer(a, 0));
                case "CODE" -> BigDecimal.valueOf(text(a.get(0)).charAt(0));
                case "VALUE" -> number(a.get(0));
                case "T" -> a.get(0) instanceof String s ? s : "";
                case "SQRT" -> sqrt(number(a.get(0)));
                case "EXP" -> finite(Math.exp(number(a.get(0)).doubleValue()));
                case "LN" -> finite(Math.log(number(a.get(0)).doubleValue()));
                case "LOG10" -> finite(Math.log10(number(a.get(0)).doubleValue()));
                case "LOG" -> finite(Math.log(number(a.get(0)).doubleValue())
                        / Math.log(optionalNumber(a, 1, 10).doubleValue()));
                case "POWER" -> power(number(a.get(0)), number(a.get(1)));
                case "INT" -> decimal(number(a.get(0)).setScale(0, RoundingMode.FLOOR));
                case "TRUNC" -> scale(a, false);
                case "ROUND" -> scale(a, true);
                case "MOD" -> mod(number(a.get(0)), number(a.get(1)));
                case "SIGN" -> BigDecimal.valueOf(number(a.get(0)).signum());
                case "PI" -> PI;
                case "CEILING.MATH", "FLOOR.MATH" -> multiple(a, name.equals("CEILING.MATH"));
                case "SUM", "PRODUCT", "AVERAGE", "COUNT", "MIN", "MAX" -> aggregate(name, a);
                case "SUMPRODUCT" -> sumProduct(a);
                case "ABS" -> number(a.get(0)).abs();
                case "HOUR" -> BigDecimal.valueOf(seconds(a) / 3600);
                case "MINUTE" -> BigDecimal.valueOf(seconds(a) / 60 % 60);
                case "SECOND" -> BigDecimal.valueOf(seconds(a) % 60);
                case "TIME" -> divide(mod(number(a.get(0)).multiply(BigDecimal.valueOf(3600))
                        .add(number(a.get(1)).multiply(BigDecimal.valueOf(60))).add(number(a.get(2))),
                        SECONDS_PER_DAY), SECONDS_PER_DAY);
                default -> throw new Failure("#NAME?", name);
            };
        } catch (IndexOutOfBoundsException invalidArgument) {
            throw failure("#VALUE!");
        }
    }

    private static String slice(String name, List<Object> args) {
        String s = text(args.get(0));
        int start = name.equals("MID") ? integer(args, 1) - 1 : 0;
        int count = integer(optionalNumber(args, name.equals("MID") ? 2 : 1, 1));
        if (start < 0 || count < 0) throw failure("#VALUE!");
        if (name.equals("RIGHT")) return s.substring(Math.max(0, s.length() - count));
        start = Math.min(start, s.length());
        return s.substring(start, start + Math.min(count, s.length() - start));
    }

    private static BigDecimal find(List<Object> args, boolean insensitive) {
        String needle = text(args.get(0));
        String haystack = text(args.get(1));
        int start = integer(optionalNumber(args, 2, 1)) - 1;
        if (start < 0 || start > haystack.length()) throw failure("#VALUE!");
        int found = insensitive ? haystack.toUpperCase(Locale.ROOT).indexOf(needle.toUpperCase(Locale.ROOT), start)
                : haystack.indexOf(needle, start);
        if (found < 0) throw failure("#VALUE!");
        return BigDecimal.valueOf(found + 1L);
    }

    private static String substitute(List<Object> args) {
        String source = text(args.get(0)), old = text(args.get(1)), replacement = text(args.get(2));
        int instance = integer(optionalNumber(args, 3, 0));
        if (args.size() > 3 && instance <= 0) throw failure("#VALUE!");
        if (old.isEmpty()) return source;
        if (instance == 0) return source.replace(old, replacement);
        int spot = -old.length();
        for (int i = 0; i < instance; i++) {
            spot = source.indexOf(old, spot + old.length());
            if (spot < 0) return source;
        }
        return source.substring(0, spot) + replacement + source.substring(spot + old.length());
    }

    private static String replace(List<Object> args) {
        String source = text(args.get(0));
        int start = integer(args, 1) - 1, count = integer(args, 2);
        if (start < 0 || count < 0) throw failure("#VALUE!");
        start = Math.min(start, source.length());
        return source.substring(0, start) + text(args.get(3))
                + source.substring(start + Math.min(count, source.length() - start));
    }

    private static String repeat(List<Object> args) {
        String source = text(args.get(0));
        int count = integer(args, 1);
        if (count < 0 || (long) source.length() * count > 32767) throw failure("#VALUE!");
        return source.repeat(count);
    }

    private static String proper(String source) {
        var output = new StringBuilder();
        boolean newWord = true;
        for (int i = 0; i < source.length(); i++) {
            char ch = source.charAt(i);
            output.append(newWord ? Character.toUpperCase(ch) : Character.toLowerCase(ch));
            newWord = !Character.isLetter(ch);
        }
        return output.toString();
    }

    private static String character(int number) {
        if (number < 1 || number > 255) throw failure("#VALUE!");
        return String.valueOf((char) number);
    }

    private static BigDecimal scale(List<Object> args, boolean round) {
        int places = integer(optionalNumber(args, 1, 0));
        if (Math.abs((long) places) > MAX_ROUND_PLACES) throw failure("#NUM!");
        return decimal(number(args.get(0)).setScale(places, round ? RoundingMode.HALF_UP : RoundingMode.DOWN));
    }

    private static BigDecimal multiple(List<Object> a, boolean ceiling) {
        BigDecimal x = number(a.get(0)), significance = optionalNumber(a, 1, 1).abs();
        boolean flip = x.signum() < 0 && optionalNumber(a, 2, 0).signum() != 0;
        if (significance.signum() == 0) return BigDecimal.ZERO;
        return decimal(x.divide(significance, 0, ceiling != flip ? RoundingMode.CEILING : RoundingMode.FLOOR)
                .multiply(significance));
    }

    private static BigDecimal aggregate(String name, List<Object> args) {
        BigDecimal result = name.equals("PRODUCT") ? BigDecimal.ONE : BigDecimal.ZERO;
        int count = 0;
        for (Object arg : args) {
            for (Object element : vector(arg)) {
                if (element == null) continue;
                BigDecimal value = optionalValue(element, null);
                if (value == null) continue;
                result = switch (name) {
                    case "PRODUCT" -> decimal(result.multiply(value));
                    case "MIN" -> count == 0 ? value : result.min(value);
                    case "MAX" -> count == 0 ? value : result.max(value);
                    case "COUNT" -> result;
                    default -> decimal(result.add(value));
                };
                count++;
            }
        }
        return switch (name) {
            case "COUNT" -> BigDecimal.valueOf(count);
            case "AVERAGE" -> divide(result, BigDecimal.valueOf(count));
            default -> count == 0 ? BigDecimal.ZERO : result;
        };
    }

    private static BigDecimal sumProduct(List<Object> args) {
        List<List<?>> vectors = args.stream().map(XlsxFormula::vector).toList();
        int length = vectors.get(0).size();
        if (vectors.stream().anyMatch(v -> v.size() != length)) throw failure("#VALUE!");
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < length; i++) {
            BigDecimal product = BigDecimal.ONE;
            for (List<?> vector : vectors) product = decimal(product.multiply(optionalValue(vector.get(i), BigDecimal.ZERO)));
            total = decimal(total.add(product));
        }
        return total;
    }

    private static List<?> vector(Object value) {
        return value instanceof List<?> list ? list : java.util.Collections.singletonList(value);
    }

    private static long seconds(List<Object> a) {
        BigDecimal serial = number(a.get(0));
        return Math.min(86399, serial.subtract(serial.setScale(0, RoundingMode.FLOOR)).multiply(SECONDS_PER_DAY)
                .setScale(0, RoundingMode.HALF_UP).longValue());
    }

    private static BigDecimal optionalNumber(List<Object> args, int index, long fallback) {
        return args.size() > index ? number(args.get(index)) : BigDecimal.valueOf(fallback);
    }

    private static BigDecimal optionalValue(Object arg, BigDecimal fallback) {
        try {
            return number(arg);
        } catch (Failure error) {
            return fallback;
        }
    }

    private static int integer(List<Object> args, int index) {
        return integer(number(args.get(index)));
    }

    private static int integer(BigDecimal number) {
        return number.max(BigDecimal.valueOf(Integer.MIN_VALUE)).min(BigDecimal.valueOf(Integer.MAX_VALUE)).intValue();
    }

    static BigDecimal number(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal d) return d;
        if (value instanceof Number || value instanceof String) return parseDecimal(value.toString());
        if (value instanceof Boolean b) return b ? BigDecimal.ONE : BigDecimal.ZERO;
        throw failure("#VALUE!");
    }

    static BigDecimal parseDecimal(String text) {
        try {
            return decimal(new BigDecimal(text.trim()));
        } catch (NumberFormatException invalid) {
            throw failure("#VALUE!");
        }
    }

    private static BigDecimal decimal(BigDecimal number) {
        return number.stripTrailingZeros();
    }

    static String text(Object value) {
        if (value == null) return "";
        if (value instanceof Double d) return GbPrint.formatDouble(d);
        if (value instanceof BigDecimal d) return GbPrint.format(d);
        if (value instanceof Boolean b) return b ? "TRUE" : "FALSE";
        return value.toString();
    }

    private static double finite(double n) {
        if (!Double.isFinite(n)) throw failure("#NUM!");
        return n;
    }

    private static BigDecimal divide(BigDecimal x, BigDecimal y) {
        if (y.signum() == 0) throw failure("#DIV/0!");
        try {
            return decimal(x.divide(y));
        } catch (ArithmeticException inexact) {
            return decimal(x.divide(y, DIVISION));
        }
    }

    private static BigDecimal mod(BigDecimal x, BigDecimal y) {
        if (y.signum() == 0) throw failure("#DIV/0!");
        return decimal(x.subtract(x.divide(y, 0, RoundingMode.FLOOR).multiply(y)));
    }

    private static BigDecimal sqrt(BigDecimal x) {
        if (x.signum() < 0) throw failure("#NUM!");
        try {
            return decimal(x.sqrt(MathContext.UNLIMITED));
        } catch (ArithmeticException inexact) {
            return decimal(x.sqrt(DIVISION));
        }
    }

    private static Number power(BigDecimal x, BigDecimal y) {
        if (y.scale() <= 0) {
            try {
                int exponent = y.intValueExact();
                if (exponent >= 0) return decimal(x.pow(exponent));
                return decimal(BigDecimal.ONE.divide(x.pow(Math.negateExact(exponent)), DIVISION));
            } catch (ArithmeticException invalidPower) {
                throw failure("#NUM!");
            }
        }
        return finite(Math.pow(x.doubleValue(), y.doubleValue()));
    }

    static Failure failure(String error) {
        return new Failure(error, "");
    }
}
