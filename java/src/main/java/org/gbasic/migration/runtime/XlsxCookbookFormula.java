package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Excel formula lexer, parser, dependency extractor, and exact {@link BigDecimal} evaluator
 * matching gBASIC's xlsx module.
 */
final class XlsxCookbookFormula {
    private static final MathContext DIV_CONTEXT = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    enum Kind {
        EMPTY, NUMBER, BOOLEAN, STRING, ERROR
    }

    record Val(Kind kind, BigDecimal num, boolean bool, String str, boolean money) {
        Val(Kind kind, BigDecimal num, boolean bool, String str) {
            this(kind, num, bool, str, false);
        }

        static final Val EMPTY = new Val(Kind.EMPTY, BigDecimal.ZERO, false, "", false);

        static Val num(BigDecimal d) {
            return num(d, false);
        }

        static Val num(BigDecimal d, boolean money) {
            if (d == null) {
                return err("#NUM!");
            }
            return new Val(Kind.NUMBER, normalize(d), false, "", money);
        }

        static Val num(long n) {
            return new Val(Kind.NUMBER, BigDecimal.valueOf(n), false, "");
        }

        static Val bool(boolean b) {
            return new Val(Kind.BOOLEAN, b ? BigDecimal.ONE : BigDecimal.ZERO, b, "");
        }

        static Val str(String s) {
            return new Val(Kind.STRING, BigDecimal.ZERO, false, s == null ? "" : s);
        }

        static Val err(String code) {
            return new Val(Kind.ERROR, BigDecimal.ZERO, false, code);
        }

        Object toJavaValue() {
            return switch (kind) {
                case EMPTY -> GbPrint.Missing.UNKNOWN;
                case NUMBER -> num;
                case BOOLEAN -> bool;
                case STRING, ERROR -> str;
            };
        }

        String toText() {
            return switch (kind) {
                case EMPTY -> "";
                case NUMBER -> GbPrint.formatBigDecimal(num);
                case BOOLEAN -> bool ? "TRUE" : "FALSE";
                case STRING, ERROR -> str;
            };
        }
    }

    record EvalOutcome(Val value, boolean unsupported, String blockedBy) {}

    record CellCoord(String sheet, int col, int row) {}

    private static final Set<String> VOLATILE_FUNCTIONS = Set.of("NOW", "TODAY", "RAND", "RANDBETWEEN");

    private XlsxCookbookFormula() {}

    static BigDecimal normalize(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    static boolean isVolatileFormula(String formula) {
        if (formula == null || formula.isEmpty()) {
            return false;
        }
        int len = formula.length();
        boolean inQuotes = false;
        for (int i = 0; i < len; i++) {
            char ch = formula.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (inQuotes) {
                continue;
            }
            if (Character.isLetter(ch)) {
                int start = i;
                while (i < len && Character.isLetter(formula.charAt(i))) {
                    i++;
                }
                String word = formula.substring(start, i).toUpperCase(Locale.ROOT);
                if (VOLATILE_FUNCTIONS.contains(word)) {
                    return true;
                }
                i--;
            }
        }
        return false;
    }

    static Set<CellCoord> extractDependencies(String formula, String currentSheet) {
        Set<CellCoord> deps = new LinkedHashSet<>();
        if (formula == null || formula.isEmpty()) {
            return deps;
        }
        List<Token> tokens = tokenize(formula);
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.type == TokType.IDENT) {
                if (i + 1 < tokens.size() && tokens.get(i + 1).type == TokType.LPAREN) {
                    continue;
                }
                String sheet = currentSheet;
                String refText = t.text;
                if (i + 2 < tokens.size() && tokens.get(i + 1).type == TokType.BANG && tokens.get(i + 2).type == TokType.IDENT) {
                    sheet = unquoteSheet(t.text);
                    refText = tokens.get(i + 2).text;
                    i += 2;
                }
                int[] start = parseCellRef(refText);
                if (start == null) {
                    continue;
                }
                if (i + 2 < tokens.size() && tokens.get(i + 1).type == TokType.COLON && tokens.get(i + 2).type == TokType.IDENT) {
                    int[] end = parseCellRef(tokens.get(i + 2).text);
                    if (end != null) {
                        int c0 = Math.min(start[0], end[0]);
                        int c1 = Math.max(start[0], end[0]);
                        int r0 = Math.min(start[1], end[1]);
                        int r1 = Math.max(start[1], end[1]);
                        for (int r = r0; r <= r1; r++) {
                            for (int c = c0; c <= c1; c++) {
                                deps.add(new CellCoord(sheet, c, r));
                            }
                        }
                        i += 2;
                        continue;
                    }
                }
                deps.add(new CellCoord(sheet, start[0], start[1]));
            } else if (t.type == TokType.QUOTED_SHEET && i + 2 < tokens.size()
                    && tokens.get(i + 1).type == TokType.BANG && tokens.get(i + 2).type == TokType.IDENT) {
                String sheet = unquoteSheet(t.text);
                int[] start = parseCellRef(tokens.get(i + 2).text);
                i += 2;
                if (start == null) {
                    continue;
                }
                if (i + 2 < tokens.size() && tokens.get(i + 1).type == TokType.COLON && tokens.get(i + 2).type == TokType.IDENT) {
                    int[] end = parseCellRef(tokens.get(i + 2).text);
                    if (end != null) {
                        int c0 = Math.min(start[0], end[0]);
                        int c1 = Math.max(start[0], end[0]);
                        int r0 = Math.min(start[1], end[1]);
                        int r1 = Math.max(start[1], end[1]);
                        for (int r = r0; r <= r1; r++) {
                            for (int c = c0; c <= c1; c++) {
                                deps.add(new CellCoord(sheet, c, r));
                            }
                        }
                        i += 2;
                        continue;
                    }
                }
                deps.add(new CellCoord(sheet, start[0], start[1]));
            }
        }
        return deps;
    }

    static EvalOutcome evaluate(String formula, String currentSheet, BiFunction<String, String, Val> cellLookup) {
        if (formula == null || formula.isBlank()) {
            return new EvalOutcome(Val.EMPTY, false, "");
        }
        String src = formula.startsWith("=") ? formula.substring(1) : formula;
        Parser parser = new Parser(tokenize(src), currentSheet, cellLookup);
        Val result = parser.parseComparison();
        if (parser.unsupported) {
            return new EvalOutcome(Val.err("#NAME?"), true, parser.blockedBy);
        }
        return new EvalOutcome(result, false, "");
    }

    static int[] parseCellRef(String ref) {
        if (ref == null || ref.isEmpty()) {
            return null;
        }
        int i = 0;
        int len = ref.length();
        if (i < len && ref.charAt(i) == '$') {
            i++;
        }
        int colStart = i;
        int col = 0;
        while (i < len) {
            char ch = ref.charAt(i);
            if ((ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z')) {
                col = col * 26 + (Character.toUpperCase(ch) - 'A' + 1);
                i++;
            } else {
                break;
            }
        }
        if (i == colStart || col <= 0 || col > 16384) {
            return null;
        }
        if (i < len && ref.charAt(i) == '$') {
            i++;
        }
        int rowStart = i;
        int row = 0;
        while (i < len) {
            char ch = ref.charAt(i);
            if (ch >= '0' && ch <= '9') {
                row = row * 10 + (ch - '0');
                i++;
            } else {
                break;
            }
        }
        if (i == rowStart || i != len || row <= 0 || row > 1048576) {
            return null;
        }
        return new int[]{col - 1, row};
    }

    static String formatCellRef(int col0, int row1) {
        StringBuilder letters = new StringBuilder();
        int c = col0 + 1;
        while (c > 0) {
            letters.append((char) ('A' + (c - 1) % 26));
            c = (c - 1) / 26;
        }
        return letters.reverse().append(row1).toString();
    }

    private static String unquoteSheet(String text) {
        if (text.length() >= 2 && text.startsWith("'") && text.endsWith("'")) {
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        return text;
    }

    private enum TokType {
        NUMBER, STRING, ERROR, IDENT, QUOTED_SHEET,
        PLUS, MINUS, STAR, SLASH, CARET, PERCENT, AMP,
        EQ, NE, LT, LE, GT, GE,
        LPAREN, RPAREN, COMMA, COLON, BANG, EOF
    }

    private record Token(TokType type, String text) {}

    private static List<Token> tokenize(String s) {
        List<Token> out = new ArrayList<>();
        int i = 0;
        int n = s.length();
        while (i < n) {
            char ch = s.charAt(i);
            if (Character.isWhitespace(ch)) {
                i++;
                continue;
            }
            if ((ch >= '0' && ch <= '9') || (ch == '.' && i + 1 < n && Character.isDigit(s.charAt(i + 1)))) {
                int start = i;
                while (i < n && Character.isDigit(s.charAt(i))) i++;
                if (i < n && s.charAt(i) == '.') {
                    i++;
                    while (i < n && Character.isDigit(s.charAt(i))) i++;
                }
                if (i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                    int expPos = i;
                    i++;
                    if (i < n && (s.charAt(i) == '+' || s.charAt(i) == '-')) i++;
                    int digits = i;
                    while (i < n && Character.isDigit(s.charAt(i))) i++;
                    if (i == digits) i = expPos;
                }
                out.add(new Token(TokType.NUMBER, s.substring(start, i)));
                continue;
            }
            if (ch == '"') {
                StringBuilder sb = new StringBuilder();
                i++;
                while (i < n) {
                    if (s.charAt(i) == '"') {
                        if (i + 1 < n && s.charAt(i + 1) == '"') {
                            sb.append('"');
                            i += 2;
                        } else {
                            i++;
                            break;
                        }
                    } else {
                        sb.append(s.charAt(i++));
                    }
                }
                out.add(new Token(TokType.STRING, sb.toString()));
                continue;
            }
            if (ch == '\'') {
                int start = i++;
                while (i < n) {
                    if (s.charAt(i) == '\'') {
                        if (i + 1 < n && s.charAt(i + 1) == '\'') {
                            i += 2;
                        } else {
                            i++;
                            break;
                        }
                    } else {
                        i++;
                    }
                }
                out.add(new Token(TokType.QUOTED_SHEET, s.substring(start, i)));
                continue;
            }
            if (ch == '#') {
                int start = i++;
                while (i < n && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '/' || s.charAt(i) == '!' || s.charAt(i) == '?')) {
                    i++;
                }
                out.add(new Token(TokType.ERROR, s.substring(start, i)));
                continue;
            }
            if (Character.isLetter(ch) || ch == '_' || ch == '$') {
                int start = i++;
                while (i < n) {
                    char c = s.charAt(i);
                    if (Character.isLetterOrDigit(c) || c == '_' || c == '.' || c == '$') {
                        i++;
                    } else {
                        break;
                    }
                }
                out.add(new Token(TokType.IDENT, s.substring(start, i)));
                continue;
            }
            switch (ch) {
                case '+' -> { out.add(new Token(TokType.PLUS, "+")); i++; }
                case '-' -> { out.add(new Token(TokType.MINUS, "-")); i++; }
                case '*' -> { out.add(new Token(TokType.STAR, "*")); i++; }
                case '/' -> { out.add(new Token(TokType.SLASH, "/")); i++; }
                case '^' -> { out.add(new Token(TokType.CARET, "^")); i++; }
                case '%' -> { out.add(new Token(TokType.PERCENT, "%")); i++; }
                case '&' -> { out.add(new Token(TokType.AMP, "&")); i++; }
                case '(' -> { out.add(new Token(TokType.LPAREN, "(")); i++; }
                case ')' -> { out.add(new Token(TokType.RPAREN, ")")); i++; }
                case ',' -> { out.add(new Token(TokType.COMMA, ",")); i++; }
                case ':' -> { out.add(new Token(TokType.COLON, ":")); i++; }
                case '!' -> { out.add(new Token(TokType.BANG, "!")); i++; }
                case '=' -> { out.add(new Token(TokType.EQ, "=")); i++; }
                case '<' -> {
                    if (i + 1 < n && s.charAt(i + 1) == '>') { out.add(new Token(TokType.NE, "<>")); i += 2; }
                    else if (i + 1 < n && s.charAt(i + 1) == '=') { out.add(new Token(TokType.LE, "<=")); i += 2; }
                    else { out.add(new Token(TokType.LT, "<")); i++; }
                }
                case '>' -> {
                    if (i + 1 < n && s.charAt(i + 1) == '=') { out.add(new Token(TokType.GE, ">=")); i += 2; }
                    else { out.add(new Token(TokType.GT, ">")); i++; }
                }
                default -> i++;
            }
        }
        out.add(new Token(TokType.EOF, ""));
        return out;
    }

    private static final class Parser {
        private final List<Token> tokens;
        private final String currentSheet;
        private final BiFunction<String, String, Val> lookup;
        private int pos = 0;
        boolean unsupported = false;
        String blockedBy = "";

        Parser(List<Token> tokens, String currentSheet, BiFunction<String, String, Val> lookup) {
            this.tokens = tokens;
            this.currentSheet = currentSheet;
            this.lookup = lookup;
        }

        private Token peek() {
            return tokens.get(pos);
        }

        private Token peek(int offset) {
            int idx = pos + offset;
            return idx < tokens.size() ? tokens.get(idx) : tokens.get(tokens.size() - 1);
        }

        private Token next() {
            Token t = tokens.get(pos);
            if (pos + 1 < tokens.size()) {
                pos++;
            }
            return t;
        }

        Val parseComparison() {
            Val left = parseConcat();
            while (true) {
                TokType t = peek().type;
                if (t == TokType.EQ || t == TokType.NE || t == TokType.LT || t == TokType.LE || t == TokType.GT || t == TokType.GE) {
                    next();
                    Val right = parseConcat();
                    if (left.kind == Kind.ERROR) return left;
                    if (right.kind == Kind.ERROR) return right;
                    int cmp = compareVals(left, right);
                    boolean res = switch (t) {
                        case EQ -> cmp == 0;
                        case NE -> cmp != 0;
                        case LT -> cmp < 0;
                        case LE -> cmp <= 0;
                        case GT -> cmp > 0;
                        case GE -> cmp >= 0;
                        default -> false;
                    };
                    left = Val.bool(res);
                } else {
                    break;
                }
            }
            return left;
        }

        private Val parseConcat() {
            Val left = parseAddSub();
            while (peek().type == TokType.AMP) {
                next();
                Val right = parseAddSub();
                if (left.kind == Kind.ERROR) return left;
                if (right.kind == Kind.ERROR) return right;
                left = Val.str(left.toText() + right.toText());
            }
            return left;
        }

        private Val parseAddSub() {
            Val left = parseMulDiv();
            while (peek().type == TokType.PLUS || peek().type == TokType.MINUS) {
                TokType op = next().type;
                Val right = parseMulDiv();
                if (left.kind == Kind.ERROR) return left;
                if (right.kind == Kind.ERROR) return right;
                Val a = toNumber(left);
                if (a.kind == Kind.ERROR) return a;
                Val b = toNumber(right);
                if (b.kind == Kind.ERROR) return b;
                left = Val.num(op == TokType.PLUS ? a.num.add(b.num) : a.num.subtract(b.num), a.money || b.money);
            }
            return left;
        }

        private Val parseMulDiv() {
            Val left = parsePower();
            while (peek().type == TokType.STAR || peek().type == TokType.SLASH) {
                TokType op = next().type;
                Val right = parsePower();
                if (left.kind == Kind.ERROR) return left;
                if (right.kind == Kind.ERROR) return right;
                Val a = toNumber(left);
                if (a.kind == Kind.ERROR) return a;
                Val b = toNumber(right);
                if (b.kind == Kind.ERROR) return b;
                boolean money = a.money || b.money;
                if (op == TokType.STAR) {
                    left = Val.num(a.num.multiply(b.num), money);
                } else {
                    if (b.num.compareTo(BigDecimal.ZERO) == 0) {
                        left = Val.err("#DIV/0!");
                    } else {
                        left = Val.num(a.num.divide(b.num, DIV_CONTEXT), money);
                    }
                }
            }
            return left;
        }

        private Val parsePower() {
            Val left = parseUnary();
            while (peek().type == TokType.CARET) {
                next();
                Val right = parseUnary();
                if (left.kind == Kind.ERROR) return left;
                if (right.kind == Kind.ERROR) return right;
                Val a = toNumber(left);
                if (a.kind == Kind.ERROR) return a;
                Val b = toNumber(right);
                if (b.kind == Kind.ERROR) return b;
                left = powDecimal(a.num, b.num, a.money || b.money);
            }
            return left;
        }

        private static Val powDecimal(BigDecimal base, BigDecimal exp, boolean moneyProvenance) {
            try {
                int intExp = exp.intValueExact();
                if (intExp == 0) {
                    return Val.num(BigDecimal.ONE, moneyProvenance);
                }
                if (base.compareTo(BigDecimal.ZERO) == 0) {
                    return intExp < 0 ? Val.err("#DIV/0!") : Val.num(BigDecimal.ZERO, moneyProvenance);
                }
                if (intExp > 0) {
                    if (intExp <= 1000) {
                        return Val.num(base.pow(intExp), moneyProvenance);
                    }
                    if (intExp <= 999_999_999) {
                        return Val.num(base.pow(intExp, DIV_CONTEXT), moneyProvenance);
                    }
                    return Val.err("#NUM!");
                }
                int absExp = -intExp;
                if (intExp == Integer.MIN_VALUE || absExp > 999_999_999) {
                    return Val.err("#NUM!");
                }
                BigDecimal denom = absExp == 1
                        ? base
                        : (absExp <= 1000 ? base.pow(absExp) : base.pow(absExp, DIV_CONTEXT));
                return Val.num(BigDecimal.ONE.divide(denom, DIV_CONTEXT), moneyProvenance);
            } catch (ArithmeticException e) {
                // Integer exponent that overflowed int/BigDecimal stays an error rather than degrading to double
                if (exp.stripTrailingZeros().scale() <= 0) {
                    return Val.err("#NUM!");
                }
            }
            if (moneyProvenance) {
                return Val.err("#VALUE!");
            }
            double r = Math.pow(base.doubleValue(), exp.doubleValue());
            if (!Double.isFinite(r)) {
                return Val.err("#NUM!");
            }
            return Val.num(BigDecimal.valueOf(r));
        }

        private Val parseUnary() {
            if (peek().type == TokType.PLUS) {
                next();
                return parseUnary();
            }
            if (peek().type == TokType.MINUS) {
                next();
                Val v = parseUnary();
                if (v.kind == Kind.ERROR) return v;
                Val n = toNumber(v);
                if (n.kind == Kind.ERROR) return n;
                return Val.num(n.num.negate(), n.money);
            }
            return parsePostfix();
        }

        private Val parsePostfix() {
            Val v = parsePrimary();
            while (peek().type == TokType.PERCENT) {
                next();
                if (v.kind == Kind.ERROR) return v;
                Val n = toNumber(v);
                if (n.kind == Kind.ERROR) return n;
                v = Val.num(n.num.divide(HUNDRED, DIV_CONTEXT), n.money);
            }
            return v;
        }

        private Val parsePrimary() {
            Token t = peek();
            if (t.type == TokType.NUMBER) {
                next();
                return Val.num(new BigDecimal(t.text));
            }
            if (t.type == TokType.STRING) {
                next();
                return Val.str(t.text);
            }
            if (t.type == TokType.ERROR) {
                next();
                return Val.err(t.text);
            }
            if (t.type == TokType.LPAREN) {
                next();
                Val inner = parseComparison();
                if (peek().type == TokType.RPAREN) {
                    next();
                }
                return inner;
            }
            if (t.type == TokType.QUOTED_SHEET && peek(1).type == TokType.BANG && peek(2).type == TokType.IDENT) {
                String sheet = unquoteSheet(next().text);
                next(); // !
                String ref = next().text.replace("$", "").toUpperCase(Locale.ROOT);
                return lookup.apply(sheet, ref);
            }
            if (t.type == TokType.IDENT) {
                if (peek(1).type == TokType.LPAREN) {
                    return parseFunctionCall();
                }
                if (peek(1).type == TokType.BANG && peek(2).type == TokType.IDENT) {
                    String sheet = next().text;
                    next(); // !
                    String ref = next().text.replace("$", "").toUpperCase(Locale.ROOT);
                    return lookup.apply(sheet, ref);
                }
                next();
                String upper = t.text.toUpperCase(Locale.ROOT);
                if ("TRUE".equals(upper)) return Val.bool(true);
                if ("FALSE".equals(upper)) return Val.bool(false);
                if (parseCellRef(t.text) != null) {
                    return lookup.apply(currentSheet, t.text.replace("$", "").toUpperCase(Locale.ROOT));
                }
                unsupported = true;
                blockedBy = upper;
                return Val.err("#NAME?");
            }
            return Val.err("#VALUE!");
        }

        private record Arg(boolean isRange, List<Val> rangeVals, Val scalarVal) {}

        private Val parseFunctionCall() {
            String rawName = next().text;
            String fn = rawName.toUpperCase(Locale.ROOT);
            next(); // (
            List<Arg> args = new ArrayList<>();
            if (peek().type != TokType.RPAREN && peek().type != TokType.EOF) {
                while (true) {
                    args.add(parseArg());
                    if (peek().type == TokType.COMMA) {
                        next();
                    } else {
                        break;
                    }
                }
            }
            if (peek().type == TokType.RPAREN) {
                next();
            }
            return evalFunction(fn, args);
        }

        private Arg parseArg() {
            int saved = pos;
            String sheet = currentSheet;
            if ((peek().type == TokType.IDENT || peek().type == TokType.QUOTED_SHEET)
                    && peek(1).type == TokType.BANG && peek(2).type == TokType.IDENT && peek(3).type == TokType.COLON
                    && peek(4).type == TokType.IDENT) {
                sheet = unquoteSheet(next().text);
                next(); // !
                int[] start = parseCellRef(next().text);
                next(); // :
                int[] end = parseCellRef(next().text);
                if (start != null && end != null && (peek().type == TokType.COMMA || peek().type == TokType.RPAREN)) {
                    return new Arg(true, expandRange(sheet, start, end), Val.EMPTY);
                }
                pos = saved;
            } else if (peek().type == TokType.IDENT && peek(1).type == TokType.COLON && peek(2).type == TokType.IDENT) {
                int[] start = parseCellRef(next().text);
                next(); // :
                int[] end = parseCellRef(next().text);
                if (start != null && end != null && (peek().type == TokType.COMMA || peek().type == TokType.RPAREN)) {
                    return new Arg(true, expandRange(sheet, start, end), Val.EMPTY);
                }
                pos = saved;
            }
            return new Arg(false, List.of(), parseComparison());
        }

        private List<Val> expandRange(String sheet, int[] start, int[] end) {
            int c0 = Math.min(start[0], end[0]);
            int c1 = Math.max(start[0], end[0]);
            int r0 = Math.min(start[1], end[1]);
            int r1 = Math.max(start[1], end[1]);
            List<Val> vals = new ArrayList<>();
            for (int r = r0; r <= r1; r++) {
                for (int c = c0; c <= c1; c++) {
                    vals.add(lookup.apply(sheet, formatCellRef(c, r)));
                }
            }
            return vals;
        }

        private Val evalFunction(String fn, List<Arg> args) {
            switch (fn) {
                case "SUM" -> {
                    BigDecimal sum = BigDecimal.ZERO;
                    boolean money = false;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.NUMBER) {
                                    sum = sum.add(v.num);
                                    money |= v.money;
                                }
                            }
                        } else {
                            if (a.scalarVal.kind == Kind.ERROR) return a.scalarVal;
                            Val n = toNumber(a.scalarVal);
                            if (n.kind == Kind.ERROR) return n;
                            sum = sum.add(n.num);
                            money |= n.money;
                        }
                    }
                    return Val.num(sum, money);
                }
                case "AVERAGE" -> {
                    BigDecimal sum = BigDecimal.ZERO;
                    long count = 0;
                    boolean money = false;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.NUMBER) {
                                    sum = sum.add(v.num);
                                    money |= v.money;
                                    count++;
                                }
                            }
                        } else {
                            if (a.scalarVal.kind == Kind.ERROR) return a.scalarVal;
                            Val n = toNumber(a.scalarVal);
                            if (n.kind == Kind.ERROR) return n;
                            sum = sum.add(n.num);
                            money |= n.money;
                            count++;
                        }
                    }
                    return count == 0 ? Val.err("#DIV/0!") : Val.num(sum.divide(BigDecimal.valueOf(count), DIV_CONTEXT), money);
                }
                case "MIN" -> {
                    BigDecimal best = null;
                    boolean money = false;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.NUMBER) {
                                    money |= v.money;
                                    if (best == null || v.num.compareTo(best) < 0) best = v.num;
                                }
                            }
                        } else {
                            if (a.scalarVal.kind == Kind.ERROR) return a.scalarVal;
                            Val n = toNumber(a.scalarVal);
                            if (n.kind == Kind.ERROR) return n;
                            money |= n.money;
                            if (best == null || n.num.compareTo(best) < 0) best = n.num;
                        }
                    }
                    return Val.num(best != null ? best : BigDecimal.ZERO, money);
                }
                case "MAX" -> {
                    BigDecimal best = null;
                    boolean money = false;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.NUMBER) {
                                    money |= v.money;
                                    if (best == null || v.num.compareTo(best) > 0) best = v.num;
                                }
                            }
                        } else {
                            if (a.scalarVal.kind == Kind.ERROR) return a.scalarVal;
                            Val n = toNumber(a.scalarVal);
                            if (n.kind == Kind.ERROR) return n;
                            money |= n.money;
                            if (best == null || n.num.compareTo(best) > 0) best = n.num;
                        }
                    }
                    return Val.num(best != null ? best : BigDecimal.ZERO, money);
                }
                case "COUNT" -> {
                    long count = 0;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.NUMBER) count++;
                            }
                        } else if (a.scalarVal.kind == Kind.NUMBER || a.scalarVal.kind == Kind.BOOLEAN) {
                            count++;
                        }
                    }
                    return Val.num(count);
                }
                case "COUNTA" -> {
                    long count = 0;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind != Kind.EMPTY) count++;
                            }
                        } else if (a.scalarVal.kind != Kind.EMPTY) {
                            count++;
                        }
                    }
                    return Val.num(count);
                }
                case "IF" -> {
                    if (args.size() < 2) return Val.err("#VALUE!");
                    Val cond = args.get(0).scalarVal;
                    if (cond.kind == Kind.ERROR) return cond;
                    boolean truth = switch (cond.kind) {
                        case BOOLEAN -> cond.bool;
                        case NUMBER -> cond.num.compareTo(BigDecimal.ZERO) != 0;
                        case EMPTY -> false;
                        default -> false;
                    };
                    if (truth) {
                        return args.get(1).scalarVal;
                    }
                    return args.size() >= 3 ? args.get(2).scalarVal : Val.bool(false);
                }
                case "IFERROR" -> {
                    if (args.size() < 2) return Val.err("#VALUE!");
                    Val first = args.get(0).scalarVal;
                    return first.kind == Kind.ERROR ? args.get(1).scalarVal : first;
                }
                case "ROUND" -> {
                    if (args.size() < 2) return Val.err("#VALUE!");
                    Val v = args.get(0).scalarVal;
                    Val d = args.get(1).scalarVal;
                    if (v.kind == Kind.ERROR) return v;
                    if (d.kind == Kind.ERROR) return d;
                    Val nv = toNumber(v);
                    Val nd = toNumber(d);
                    if (nv.kind == Kind.ERROR) return nv;
                    if (nd.kind == Kind.ERROR) return nd;
                    int digits = nd.num.intValue();
                    return Val.num(nv.num.setScale(digits, RoundingMode.HALF_UP), nv.money);
                }
                case "ABS" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    Val v = toNumber(args.get(0).scalarVal);
                    return v.kind == Kind.ERROR ? v : Val.num(v.num.abs(), v.money);
                }
                case "INT" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    Val v = toNumber(args.get(0).scalarVal);
                    return v.kind == Kind.ERROR ? v : Val.num(v.num.setScale(0, RoundingMode.FLOOR), v.money);
                }
                case "AND" -> {
                    boolean result = true;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.BOOLEAN) result &= v.bool;
                                else if (v.kind == Kind.NUMBER) result &= (v.num.compareTo(BigDecimal.ZERO) != 0);
                            }
                        } else {
                            Val v = a.scalarVal;
                            if (v.kind == Kind.ERROR) return v;
                            if (v.kind == Kind.BOOLEAN) result &= v.bool;
                            else if (v.kind == Kind.NUMBER) result &= (v.num.compareTo(BigDecimal.ZERO) != 0);
                        }
                    }
                    return Val.bool(result);
                }
                case "OR" -> {
                    boolean result = false;
                    for (Arg a : args) {
                        if (a.isRange) {
                            for (Val v : a.rangeVals) {
                                if (v.kind == Kind.ERROR) return v;
                                if (v.kind == Kind.BOOLEAN) result |= v.bool;
                                else if (v.kind == Kind.NUMBER) result |= (v.num.compareTo(BigDecimal.ZERO) != 0);
                            }
                        } else {
                            Val v = a.scalarVal;
                            if (v.kind == Kind.ERROR) return v;
                            if (v.kind == Kind.BOOLEAN) result |= v.bool;
                            else if (v.kind == Kind.NUMBER) result |= (v.num.compareTo(BigDecimal.ZERO) != 0);
                        }
                    }
                    return Val.bool(result);
                }
                case "NOT" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    Val v = args.get(0).scalarVal;
                    if (v.kind == Kind.ERROR) return v;
                    boolean b = v.kind == Kind.BOOLEAN ? v.bool : (v.kind == Kind.NUMBER && v.num.compareTo(BigDecimal.ZERO) != 0);
                    return Val.bool(!b);
                }
                case "LEN" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    Val v = args.get(0).scalarVal;
                    if (v.kind == Kind.ERROR) return v;
                    return Val.num(v.toText().length());
                }
                case "ISERROR" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    return Val.bool(args.get(0).scalarVal.kind == Kind.ERROR);
                }
                case "ISBLANK" -> {
                    if (args.isEmpty()) return Val.err("#VALUE!");
                    return Val.bool(args.get(0).scalarVal.kind == Kind.EMPTY);
                }
                default -> {
                    if (!unsupported) {
                        unsupported = true;
                        blockedBy = fn;
                    }
                    return Val.err("#NAME?");
                }
            }
        }

        private static Val toNumber(Val v) {
            return switch (v.kind) {
                case NUMBER -> v;
                case EMPTY -> Val.num(BigDecimal.ZERO);
                case BOOLEAN -> Val.num(v.bool ? BigDecimal.ONE : BigDecimal.ZERO);
                case STRING -> {
                    try {
                        yield Val.num(new BigDecimal(v.str.trim()));
                    } catch (NumberFormatException e) {
                        yield Val.err("#VALUE!");
                    }
                }
                case ERROR -> v;
            };
        }

        private static int compareVals(Val a, Val b) {
            if (a.kind == Kind.EMPTY && b.kind == Kind.EMPTY) return 0;
            if (a.kind == Kind.EMPTY) {
                if (b.kind == Kind.NUMBER) return BigDecimal.ZERO.compareTo(b.num);
                if (b.kind == Kind.STRING) return "".compareToIgnoreCase(b.str);
                if (b.kind == Kind.BOOLEAN) return Boolean.compare(false, b.bool);
            }
            if (b.kind == Kind.EMPTY) {
                if (a.kind == Kind.NUMBER) return a.num.compareTo(BigDecimal.ZERO);
                if (a.kind == Kind.STRING) return a.str.compareToIgnoreCase("");
                if (a.kind == Kind.BOOLEAN) return Boolean.compare(a.bool, false);
            }
            if (a.kind == Kind.NUMBER && b.kind == Kind.NUMBER) {
                return a.num.compareTo(b.num);
            }
            if (a.kind == Kind.STRING && b.kind == Kind.STRING) {
                return a.str.compareToIgnoreCase(b.str);
            }
            if (a.kind == Kind.BOOLEAN && b.kind == Kind.BOOLEAN) {
                return Boolean.compare(a.bool, b.bool);
            }
            return Integer.compare(typeRank(a.kind), typeRank(b.kind));
        }

        private static int typeRank(Kind k) {
            return switch (k) {
                case NUMBER -> 1;
                case STRING -> 2;
                case BOOLEAN -> 3;
                default -> 0;
            };
        }
    }
}
