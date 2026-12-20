package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class XlsxFormulaEngine {
    enum ValKind {
        EMPTY, NUMBER, BOOLEAN, STRING, ERROR, RANGE
    }

    private static final MathContext DECIMAL_DIV_MC = MathContext.DECIMAL128;

    record Val(ValKind kind, BigDecimal dec, boolean money, boolean bool, String str, RangeRef range,
               boolean rounded) {
        private Val(ValKind kind, BigDecimal dec, boolean money, boolean bool, String str, RangeRef range) {
            this(kind, dec, money, bool, str, range, false);
        }

        static final Val EMPTY = new Val(ValKind.EMPTY, null, false, false, "", null);

        static Val ofNum(long n) {
            return ofDec(BigDecimal.valueOf(n));
        }

        static Val ofNum(double d) {
            if (!Double.isFinite(d)) {
                return ofErr("#NUM!");
            }
            return ofDec(BigDecimal.valueOf(d));
        }

        static Val ofDec(BigDecimal bd) {
            return ofDec(bd, false);
        }

        static Val ofDec(BigDecimal bd, boolean money) {
            if (bd == null) {
                return ofErr("#VALUE!");
            }
            BigDecimal norm = bd.signum() == 0 ? BigDecimal.ZERO : bd.stripTrailingZeros();
            if (norm.scale() < 0 && norm.scale() > -10_000) norm = norm.setScale(0);
            return new Val(ValKind.NUMBER, norm, money, false, "", null);
        }

        static Val ofBool(boolean b) {
            return new Val(ValKind.BOOLEAN, null, false, b, "", null);
        }

        static Val ofStr(String s) {
            return new Val(ValKind.STRING, null, false, false, s == null ? "" : s, null);
        }

        static Val ofErr(String code) {
            return new Val(ValKind.ERROR, null, false, false, code, null);
        }

        static Val ofRange(RangeRef r) {
            return new Val(ValKind.RANGE, null, false, false, "", r);
        }

        static Val fromObject(Object value) {
            if (value == null || value == GbPrint.Missing.UNKNOWN) return EMPTY;
            if (value instanceof Boolean b) return ofBool(b);
            if (value instanceof String s) return ofStr(s);
            if (value instanceof Money m) return ofDec(m.amount(), true);
            if (value instanceof Number n) return ofDec(new BigDecimal(n.toString()));
            return ofErr("#VALUE!");
        }

        boolean isErr() {
            return kind == ValKind.ERROR;
        }

        BigDecimal decimalValue() {
            return dec;
        }

        Val withMoney(boolean derived) {
            return derived && !money && kind != ValKind.ERROR && kind != ValKind.EMPTY && kind != ValKind.RANGE
                    ? new Val(kind, dec, true, bool, str, range, rounded) : this;
        }

        Val asRounded() {
            return new Val(kind, dec, money, bool, str, range, true);
        }

        Object toGbasicValue() {
            return switch (kind) {
                case EMPTY -> GbPrint.Missing.UNKNOWN;
                case NUMBER -> money ? dec : XlsxFormatUtil.normalizeNumeric(dec);
                case BOOLEAN -> bool;
                case STRING, ERROR -> str;
                case RANGE -> "#VALUE!";
            };
        }

        Object toExactValue() {
            return switch (kind) {
                case EMPTY, RANGE -> GbPrint.Missing.UNKNOWN;
                case NUMBER -> dec.scale() < 0 && dec.scale() > -10_000 ? dec.setScale(0) : dec;
                case BOOLEAN -> bool;
                case STRING, ERROR -> str;
            };
        }

        String toDisplayText() {
            return switch (kind) {
                case EMPTY -> "";
                case NUMBER -> GbPrint.formatBigDecimal(dec);
                case BOOLEAN -> bool ? "TRUE" : "FALSE";
                case STRING, ERROR -> str;
                case RANGE -> "#VALUE!";
            };
        }
    }

    record RangeRef(String sheet, int r1, int c1, int r2, int c2) {}

    interface SheetLookup {
        Val cellValue(String sheet, int row1, int col0);
        int lastRow(String sheet);
        boolean hasSheet(String sheet);
        default String zeroToNegativePowerError() { return "#DIV/0!"; }
    }

    record EvalOutcome(Val value, boolean unsupported, String blockedBy) {}

    private static final Set<String> VOLATILE = Set.of(
            "NOW", "TODAY", "RAND", "RANDBETWEEN", "OFFSET", "INDIRECT", "INFO", "CELL"
    );

    private XlsxFormulaEngine() {}

    static boolean containsVolatile(String formula) {
        if (formula == null) {
            return false;
        }
        int n = formula.length();
        boolean inQuote = false;
        for (int i = 0; i < n; i++) {
            char ch = formula.charAt(i);
            if (ch == '"') {
                inQuote = !inQuote;
                continue;
            }
            if (inQuote) {
                continue;
            }
            if (Character.isLetter(ch)) {
                int start = i;
                while (i < n && Character.isLetter(formula.charAt(i))) {
                    i++;
                }
                String word = formula.substring(start, i).toUpperCase(Locale.ROOT);
                if (VOLATILE.contains(word)) {
                    return true;
                }
                i--;
            }
        }
        return false;
    }

    static List<int[]> directCellDependencies(String formula, String currentSheet) {
        List<int[]> deps = new ArrayList<>();
        if (formula == null) {
            return deps;
        }
        Parser p = new Parser(formula, currentSheet, new SheetLookup() {
            @Override
            public Val cellValue(String sheet, int row1, int col0) {
                if (sheet.equals(currentSheet)) {
                    deps.add(new int[]{row1, col0});
                }
                return Val.ofNum(0);
            }

            @Override
            public int lastRow(String sheet) {
                return 0;
            }

            @Override
            public boolean hasSheet(String sheet) {
                return true;
            }
        });
        p.collectDependencies(deps);
        return deps;
    }

    static EvalOutcome evaluate(String formula, String currentSheet, SheetLookup lookup) {
        Parser parser = new Parser(formula, currentSheet, lookup);
        try {
            Val result = parser.parseAndEval();
            return new EvalOutcome(result, parser.unsupported, parser.blockedBy);
        } catch (ArithmeticException | java.time.DateTimeException outOfRange) {
            return new EvalOutcome(Val.ofErr("#NUM!"), false, "");
        }
    }

    private enum TokKind {
        NUM, STR, BOOL, ERR, IDENT, CELL_REF, SHEET_PREFIX,
        LPAREN, RPAREN, COMMA, COLON,
        PLUS, MINUS, STAR, SLASH, CARET, PERCENT, AMP,
        EQ, NE, LT, LE, GT, GE,
        EOF
    }

    private record Tok(TokKind kind, String text) {}

    private static final class Parser {
        private final String src;
        private final String currentSheet;
        private final SheetLookup lookup;
        private final List<Tok> tokens;
        private int pos;
        boolean unsupported;
        String blockedBy = "";

        Parser(String src, String currentSheet, SheetLookup lookup) {
            this.src = src == null ? "" : src.trim();
            this.currentSheet = currentSheet;
            this.lookup = lookup;
            this.tokens = tokenize(this.src);
            this.pos = 0;
        }

        void collectDependencies(List<int[]> deps) {
            for (int i = 0; i < tokens.size(); i++) {
                Tok t = tokens.get(i);
                if (t.kind == TokKind.SHEET_PREFIX) {
                    i++;
                    continue;
                }
                if (t.kind == TokKind.CELL_REF) {
                    int[] a = XlsxFormatUtil.parseCellRef(t.text);
                    if (a != null) {
                        if (i + 2 < tokens.size() && tokens.get(i + 1).kind == TokKind.COLON
                                && tokens.get(i + 2).kind == TokKind.CELL_REF) {
                            int[] b = XlsxFormatUtil.parseCellRef(tokens.get(i + 2).text);
                            if (b != null) {
                                int r1 = Math.min(a[1], b[1]);
                                int r2 = Math.max(a[1], b[1]);
                                int c1 = Math.min(a[0], b[0]);
                                int c2 = Math.max(a[0], b[0]);
                                for (int r = r1; r <= r2; r++) {
                                    for (int c = c1; c <= c2; c++) {
                                        deps.add(new int[]{r, c});
                                    }
                                }
                                i += 2;
                                continue;
                            }
                        }
                        deps.add(new int[]{a[1], a[0]});
                    }
                }
            }
        }

        Val parseAndEval() {
            if (tokens.isEmpty() || peek().kind == TokKind.EOF) {
                return Val.EMPTY;
            }
            Val v = parseComparison();
            if (v.kind == ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            return v;
        }

        private Tok peek() {
            return pos < tokens.size() ? tokens.get(pos) : new Tok(TokKind.EOF, "");
        }

        private Tok peek(int offset) {
            int idx = pos + offset;
            return idx < tokens.size() ? tokens.get(idx) : new Tok(TokKind.EOF, "");
        }

        private Tok next() {
            Tok t = peek();
            if (pos < tokens.size()) {
                pos++;
            }
            return t;
        }

        private boolean match(TokKind kind) {
            if (peek().kind == kind) {
                pos++;
                return true;
            }
            return false;
        }

        private Val parseComparison() {
            Val left = parseConcat();
            while (true) {
                TokKind k = peek().kind;
                if (k == TokKind.EQ || k == TokKind.NE || k == TokKind.LT
                        || k == TokKind.LE || k == TokKind.GT || k == TokKind.GE) {
                    next();
                    Val right = parseConcat();
                    left = evalComparison(k, left, right);
                } else {
                    break;
                }
            }
            return left;
        }

        private Val parseConcat() {
            Val left = parseAdditive();
            while (match(TokKind.AMP)) {
                Val right = parseAdditive();
                if (left.isErr()) {
                    return left;
                }
                if (right.isErr()) {
                    return right;
                }
                left = Val.ofStr(left.toDisplayText() + right.toDisplayText()).withMoney(left.money || right.money);
            }
            return left;
        }

        private Val parseAdditive() {
            Val left = parseMultiplicative();
            while (peek().kind == TokKind.PLUS || peek().kind == TokKind.MINUS) {
                TokKind op = next().kind;
                Val right = parseMultiplicative();
                left = evalArith(op, left, right);
            }
            return left;
        }

        private Val parseMultiplicative() {
            Val left = parsePower();
            while (peek().kind == TokKind.STAR || peek().kind == TokKind.SLASH) {
                TokKind op = next().kind;
                Val right = parsePower();
                left = evalArith(op, left, right);
            }
            return left;
        }

        private Val parsePower() {
            Val left = parsePostfix();
            while (match(TokKind.CARET)) {
                Val right = parsePostfix();
                left = evalArith(TokKind.CARET, left, right);
            }
            return left;
        }

        private Val parsePostfix() {
            Val val = parseUnary();
            while (match(TokKind.PERCENT)) {
                if (val.isErr()) {
                    return val;
                }
                BigDecimal bd = toDecimal(val);
                if (bd == null) {
                    return Val.ofErr("#VALUE!");
                }
                val = Val.ofDec(bd.movePointLeft(2), val.money);
            }
            return val;
        }

        private Val parseUnary() {
            if (match(TokKind.PLUS)) {
                Val v = parseUnary();
                if (v.isErr()) {
                    return v;
                }
                BigDecimal bd = toDecimal(v);
                return bd == null ? Val.ofErr("#VALUE!") : Val.ofDec(bd, v.money);
            }
            if (match(TokKind.MINUS)) {
                Val v = parseUnary();
                if (v.isErr()) {
                    return v;
                }
                BigDecimal bd = toDecimal(v);
                return bd == null ? Val.ofErr("#VALUE!") : Val.ofDec(bd.negate(), v.money);
            }
            return parsePrimary();
        }

        private Val parsePrimary() {
            Tok t = peek();
            switch (t.kind) {
                case NUM -> {
                    next();
                    BigDecimal bd = XlsxFormatUtil.tryParseDecimal(t.text);
                    return bd != null ? Val.ofDec(bd) : Val.ofErr("#NUM!");
                }
                case STR -> {
                    next();
                    return Val.ofStr(t.text);
                }
                case BOOL -> {
                    next();
                    return Val.ofBool(t.text.equalsIgnoreCase("TRUE"));
                }
                case ERR -> {
                    next();
                    return Val.ofErr(t.text);
                }
                case LPAREN -> {
                    next();
                    Val v = parseComparison();
                    match(TokKind.RPAREN);
                    return v;
                }
                case SHEET_PREFIX -> {
                    next();
                    return parseReference(t.text);
                }
                case CELL_REF -> {
                    return parseReference(currentSheet);
                }
                case IDENT -> {
                    if (peek(1).kind == TokKind.LPAREN) {
                        String fnName = next().text;
                        return parseFunctionCall(fnName);
                    }
                    if (peek(1).kind == TokKind.COLON && peek(2).kind == TokKind.IDENT) {
                        return parseReference(currentSheet);
                    }
                    next();
                    markUnsupported(t.text);
                    return Val.ofErr("#NAME?");
                }
                default -> {
                    next();
                    return Val.ofErr("#VALUE!");
                }
            }
        }

        private Val parseReference(String sheet) {
            if (sheet.startsWith("[")) {
                markUnsupported("external reference");
                if (peek().kind == TokKind.CELL_REF || peek().kind == TokKind.IDENT) {
                    next();
                    if (match(TokKind.COLON)) {
                        next();
                    }
                }
                return Val.ofErr("#REF!");
            }
            if (!lookup.hasSheet(sheet)) {
                if (peek().kind == TokKind.CELL_REF || peek().kind == TokKind.IDENT) {
                    next();
                    if (match(TokKind.COLON)) {
                        next();
                    }
                }
                return Val.ofErr("#REF!");
            }
            Tok first = next();
            if (match(TokKind.COLON)) {
                Tok second = next();
                if (first.kind == TokKind.CELL_REF && second.kind == TokKind.CELL_REF) {
                    int[] a = XlsxFormatUtil.parseCellRef(first.text);
                    int[] b = XlsxFormatUtil.parseCellRef(second.text);
                    if (a == null || b == null) {
                        return Val.ofErr("#REF!");
                    }
                    return Val.ofRange(new RangeRef(sheet, Math.min(a[1], b[1]), Math.min(a[0], b[0]),
                            Math.max(a[1], b[1]), Math.max(a[0], b[0])));
                }
                int c1 = XlsxFormatUtil.parseColLetters(first.text.replace("$", ""));
                int c2 = XlsxFormatUtil.parseColLetters(second.text.replace("$", ""));
                if (c1 >= 0 && c2 >= 0) {
                    int lastRow = Math.max(1, lookup.lastRow(sheet));
                    return Val.ofRange(new RangeRef(sheet, 1, Math.min(c1, c2), lastRow, Math.max(c1, c2)));
                }
                return Val.ofErr("#REF!");
            }
            int[] cell = XlsxFormatUtil.parseCellRef(first.text);
            if (cell == null) {
                return Val.ofErr("#REF!");
            }
            return lookup.cellValue(sheet, cell[1], cell[0]);
        }

        private Val parseFunctionCall(String rawName) {
            match(TokKind.LPAREN);
            List<Val> args = new ArrayList<>();
            if (peek().kind != TokKind.RPAREN && peek().kind != TokKind.EOF) {
                while (true) {
                    if (peek().kind == TokKind.COMMA) {
                        args.add(Val.EMPTY);
                    } else {
                        args.add(parseComparison());
                    }
                    if (!match(TokKind.COMMA)) {
                        break;
                    }
                }
            }
            match(TokKind.RPAREN);
            return evalFunction(rawName, args);
        }

        private void markUnsupported(String name) {
            if (!unsupported) {
                unsupported = true;
                blockedBy = name;
            }
        }

        private static String normalizeFnName(String raw) {
            String upper = raw.toUpperCase(Locale.ROOT);
            if (upper.startsWith("_XLFN._XLWS.")) {
                return upper.substring("_XLFN._XLWS.".length());
            }
            if (upper.startsWith("_XLFN.")) {
                return upper.substring("_XLFN.".length());
            }
            return upper;
        }

        private Val evalFunction(String rawName, List<Val> args) {
            String upperRaw = rawName.toUpperCase(Locale.ROOT);
            if (upperRaw.startsWith("_XLL.") || upperRaw.startsWith("_XLUDF.")) {
                markUnsupported(upperRaw);
                return Val.ofErr("#NAME?");
            }
            String fn = normalizeFnName(rawName);
            Val result = switch (fn) {
                case "SUM" -> fnSum(args);
                case "AVERAGE" -> fnAverage(args);
                case "MIN" -> fnMin(args);
                case "MAX" -> fnMax(args);
                case "COUNT" -> fnCount(args);
                case "COUNTA" -> fnCountA(args);
                case "ROUND" -> fnRound(args);
                case "ABS" -> fnAbs(args);
                case "INT" -> fnInt(args);
                case "IF" -> fnIf(args);
                case "IFERROR" -> fnIfError(args);
                case "IFNA" -> fnIfNa(args);
                case "NA" -> Val.ofErr("#N/A");
                case "ISNA" -> Val.ofBool(!args.isEmpty() && args.get(0).isErr() && "#N/A".equals(args.get(0).str));
                case "ISERROR" -> Val.ofBool(!args.isEmpty() && args.get(0).isErr());
                case "ISBLANK" -> Val.ofBool(args.size() == 1 && args.get(0).kind == ValKind.EMPTY);
                case "IFS" -> fnIfs(args);
                case "SWITCH" -> fnSwitch(args);
                case "AND" -> fnAnd(args);
                case "OR" -> fnOr(args);
                case "NOT" -> fnNot(args);
                case "XOR" -> fnXor(args);
                case "VLOOKUP" -> fnVlookup(args);
                case "HLOOKUP" -> fnHlookup(args);
                case "MATCH" -> fnMatch(args);
                case "INDEX" -> fnIndex(args);
                case "XLOOKUP" -> fnXlookup(args);
                case "XMATCH" -> fnXmatch(args);
                case "SUMIF" -> fnSumIf(args);
                case "COUNTIF" -> fnCountIf(args);
                case "AVERAGEIF" -> fnAverageIf(args);
                case "SUMIFS" -> fnSumIfs(args);
                case "COUNTIFS" -> fnCountIfs(args);
                case "AVERAGEIFS" -> fnAverageIfs(args);
                case "MAXIFS" -> fnMaxMinIfs(args, true);
                case "MINIFS" -> fnMaxMinIfs(args, false);
                case "CONCAT", "CONCATENATE" -> fnConcat(args);
                case "TEXTJOIN" -> fnTextJoin(args);
                case "TEXTBEFORE" -> fnTextBeforeAfter(args, true);
                case "TEXTAFTER" -> fnTextBeforeAfter(args, false);
                case "LEN" -> args.isEmpty() ? Val.ofErr("#VALUE!") : Val.ofNum(args.get(0).toDisplayText().length());
                case "UPPER" -> args.isEmpty() ? Val.ofErr("#VALUE!") : Val.ofStr(args.get(0).toDisplayText().toUpperCase(Locale.ROOT));
                case "LOWER" -> args.isEmpty() ? Val.ofErr("#VALUE!") : Val.ofStr(args.get(0).toDisplayText().toLowerCase(Locale.ROOT));
                case "TRIM" -> args.isEmpty() ? Val.ofErr("#VALUE!") : Val.ofStr(args.get(0).toDisplayText().trim().replaceAll(" +", " "));
                case "DATE" -> fnDate(args);
                case "YEAR" -> fnDatePart(args, 0);
                case "MONTH" -> fnDatePart(args, 1);
                case "DAY" -> fnDatePart(args, 2);
                case "EOMONTH" -> fnEomonth(args);
                case "EDATE" -> fnEdate(args);
                case "DAYS" -> fnDays(args);
                case "YEARFRAC" -> fnYearfrac(args);
                case "NETWORKDAYS" -> fnNetworkdays(args);
                case "ISOWEEKNUM" -> fnIsoWeekNum(args);
                case "WEEKDAY" -> fnWeekday(args);
                case "STDEV.S", "STDEV" -> fnStatVar(args, true, true);
                case "STDEV.P", "STDEVP" -> fnStatVar(args, false, true);
                case "VAR.S", "VAR" -> fnStatVar(args, true, false);
                case "VAR.P", "VARP" -> fnStatVar(args, false, false);
                case "MEDIAN" -> fnMedian(args);
                case "PERCENTILE.INC", "PERCENTILE" -> fnPercentileInc(args);
                case "QUARTILE.INC", "QUARTILE" -> fnQuartileInc(args);
                case "RANK.EQ", "RANK" -> fnRankEq(args);
                case "SMALL" -> fnSmallLarge(args, true);
                case "LARGE" -> fnSmallLarge(args, false);
                case "SUBTOTAL" -> fnSubtotal(args);
                case "AGGREGATE" -> fnAggregate(args);
                case "POWER" -> args.size() == 2 ? evalArith(TokKind.CARET, args.get(0), args.get(1))
                        : Val.ofErr("#VALUE!");
                case "SQRT", "EXP", "LN", "LOG10", "LOG", "LEFT", "RIGHT", "MID", "FIND", "SEARCH",
                        "SUBSTITUTE", "REPLACE", "REPT", "PROPER", "EXACT", "CHAR", "CODE", "VALUE", "T",
                        "TRUNC", "MOD", "SIGN", "PI", "CEILING.MATH", "FLOOR.MATH", "PRODUCT", "SUMPRODUCT",
                        "HOUR", "MINUTE", "SECOND", "TIME" -> extraFunction(fn, args);
                default -> {
                    markUnsupported(rawName);
                    yield Val.ofErr("#NAME?");
                }
            };
            return result.withMoney(args.stream().anyMatch(this::hasMoney));
        }

        private boolean hasMoney(Val value) {
            return value.money || (value.kind == ValKind.RANGE && expandRange(value.range).stream().anyMatch(v -> v.money));
        }

        private Val extraFunction(String fn, List<Val> args) {
            if (Set.of("SQRT", "EXP", "LN", "LOG10", "LOG").contains(fn)
                    && args.stream().anyMatch(this::hasMoney)) {
                return Val.ofErr("#VALUE!");
            }
            for (Val arg : args) {
                if (arg.isErr()) return arg;
                if (arg.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(arg.range)) if (cell.isErr()) return cell;
                }
            }
            var inputs = args.stream().map(arg -> arg.kind == ValKind.RANGE
                    ? expandRange(arg.range).stream().map(Parser::functionValue).toList() : functionValue(arg)).toList();
            try {
                return Val.fromObject(XlsxFormula.extraFunction(fn, inputs));
            } catch (XlsxFormula.Failure error) {
                return Val.ofErr(error.getMessage());
            }
        }

        private static Object functionValue(Val value) {
            return value.kind == ValKind.EMPTY ? null : value.toExactValue();
        }

        private List<Val> expandRange(RangeRef r) {
            List<Val> out = new ArrayList<>();
            for (int row = r.r1; row <= r.r2; row++) {
                for (int col = r.c1; col <= r.c2; col++) {
                    out.add(lookup.cellValue(r.sheet, row, col));
                }
            }
            return out;
        }

        private Val collectDecimals(List<Val> args, List<BigDecimal> out, boolean[] hasMoney, boolean skipErrors) {
            for (Val a : args) {
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.isErr()) {
                            if (!skipErrors) {
                                return cell;
                            }
                            continue;
                        }
                        if (cell.kind == ValKind.NUMBER) {
                            out.add(cell.decimalValue());
                            if (cell.money) {
                                hasMoney[0] = true;
                            }
                        }
                    }
                } else if (a.isErr()) {
                    if (!skipErrors) {
                        return a;
                    }
                } else if (a.kind == ValKind.NUMBER) {
                    out.add(a.decimalValue());
                    if (a.money) {
                        hasMoney[0] = true;
                    }
                } else if (a.kind == ValKind.BOOLEAN) {
                    out.add(a.bool ? BigDecimal.ONE : BigDecimal.ZERO);
                } else if (a.kind == ValKind.STRING) {
                    BigDecimal bd = XlsxFormatUtil.tryParseDecimal(a.str);
                    if (bd != null) {
                        out.add(bd);
                    }
                }
            }
            return null;
        }

        private static Val divideExactOrDecimal(BigDecimal num, BigDecimal den, boolean money) {
            if (den.signum() == 0) {
                return Val.ofErr("#DIV/0!");
            }
            try {
                return Val.ofDec(num.divide(den), money);
            } catch (ArithmeticException nonTerminating) {
                return Val.ofDec(num.divide(den, DECIMAL_DIV_MC), money).asRounded();
            }
        }

        private static boolean exactPowerFits(BigDecimal base, int exponent) {
            return (long) base.precision() * exponent <= 20_000;
        }

        private Val evalPow(BigDecimal a, BigDecimal b, boolean money) {
            BigDecimal bNorm = b.signum() == 0 ? BigDecimal.ZERO : b.stripTrailingZeros();
            boolean isIntExp = (bNorm.signum() == 0 || bNorm.scale() <= 0);
            if (isIntExp) {
                int exp;
                try {
                    exp = bNorm.intValueExact();
                } catch (ArithmeticException overflow) {
                    return Val.ofErr("#NUM!");
                }
                if (Math.abs((long) exp) > 999_999_999) return Val.ofErr("#NUM!");
                if (exp == 0) {
                    return Val.ofDec(BigDecimal.ONE, money);
                }
                if (exp > 0) {
                    if (a.signum() == 0) {
                        return Val.ofDec(BigDecimal.ZERO, money);
                    }
                    if (a.compareTo(BigDecimal.ONE) == 0) {
                        return Val.ofDec(BigDecimal.ONE, money);
                    }
                    if (a.compareTo(BigDecimal.ONE.negate()) == 0) {
                        return Val.ofDec((exp % 2 == 0) ? BigDecimal.ONE : BigDecimal.ONE.negate(), money);
                    }
                    if (exactPowerFits(a, exp)) {
                        return Val.ofDec(a.pow(exp), money);
                    }
                    try {
                        return Val.ofDec(a.pow(exp, DECIMAL_DIV_MC), money);
                    } catch (ArithmeticException overflow) {
                        return Val.ofErr("#NUM!");
                    }
                }
                // Negative integer exponent: exact reciprocal with DECIMAL_DIV_MC
                if (a.signum() == 0) {
                    return Val.ofErr(lookup.zeroToNegativePowerError());
                }
                if (exp == Integer.MIN_VALUE) {
                    return Val.ofErr("#NUM!");
                }
                int absExp = -exp;
                BigDecimal posPow;
                if (exactPowerFits(a, absExp)) {
                    posPow = a.pow(absExp);
                } else {
                    try {
                        posPow = a.pow(absExp, DECIMAL_DIV_MC);
                    } catch (ArithmeticException overflow) {
                        return Val.ofErr("#NUM!");
                    }
                }
                return divideExactOrDecimal(BigDecimal.ONE, posPow, money);
            }
            if (money) {
                return Val.ofErr("#VALUE!");
            }
            return Val.ofNum(Math.pow(a.doubleValue(), b.doubleValue()));
        }

        private Val fnSum(List<Val> args) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            BigDecimal s = BigDecimal.ZERO;
            for (BigDecimal bd : nums) {
                s = s.add(bd);
            }
            return Val.ofDec(s, hasMoney[0]);
        }

        private Val fnAverage(List<Val> args) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            if (nums.isEmpty()) {
                return Val.ofErr("#DIV/0!");
            }
            BigDecimal s = BigDecimal.ZERO;
            for (BigDecimal bd : nums) {
                s = s.add(bd);
            }
            return divideExactOrDecimal(s, BigDecimal.valueOf(nums.size()), hasMoney[0]);
        }

        private Val fnMin(List<Val> args) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            if (nums.isEmpty()) {
                return Val.ofDec(BigDecimal.ZERO, hasMoney[0]);
            }
            BigDecimal m = nums.get(0);
            for (BigDecimal bd : nums) {
                if (bd.compareTo(m) < 0) {
                    m = bd;
                }
            }
            return Val.ofDec(m, hasMoney[0]);
        }

        private Val fnMax(List<Val> args) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            if (nums.isEmpty()) {
                return Val.ofDec(BigDecimal.ZERO, hasMoney[0]);
            }
            BigDecimal m = nums.get(0);
            for (BigDecimal bd : nums) {
                if (bd.compareTo(m) > 0) {
                    m = bd;
                }
            }
            return Val.ofDec(m, hasMoney[0]);
        }

        private Val fnCount(List<Val> args) {
            int count = 0;
            for (Val a : args) {
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.kind == ValKind.NUMBER) {
                            count++;
                        }
                    }
                } else if (a.kind == ValKind.NUMBER || a.kind == ValKind.BOOLEAN) {
                    count++;
                } else if (a.kind == ValKind.STRING && XlsxFormatUtil.tryParseDecimal(a.str) != null) {
                    count++;
                }
            }
            return Val.ofNum(count);
        }

        private Val fnCountA(List<Val> args) {
            int count = 0;
            for (Val a : args) {
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.kind != ValKind.EMPTY) {
                            count++;
                        }
                    }
                } else if (a.kind != ValKind.EMPTY) {
                    count++;
                }
            }
            return Val.ofNum(count);
        }

        private Val fnRound(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            if (args.get(1).isErr()) {
                return args.get(1);
            }
            BigDecimal x = toDecimal(args.get(0));
            BigDecimal digits = toDecimal(args.get(1));
            if (x == null || digits == null) {
                return Val.ofErr("#VALUE!");
            }
            int d = floor(digits).intValueExact();
            if (Math.abs((long) d) > 10_000) return Val.ofErr("#NUM!");
            return Val.ofDec(x.setScale(d, RoundingMode.HALF_UP), args.get(0).money);
        }

        private Val fnAbs(List<Val> args) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            BigDecimal x = toDecimal(args.get(0));
            return x == null ? Val.ofErr("#VALUE!") : Val.ofDec(x.abs(), args.get(0).money);
        }

        private Val fnInt(List<Val> args) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            BigDecimal x = toDecimal(args.get(0));
            return x == null ? Val.ofErr("#VALUE!") : Val.ofDec(x.setScale(0, RoundingMode.FLOOR), args.get(0).money);
        }

        private Val fnIf(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            Boolean cond = toBoolean(args.get(0));
            if (cond == null) {
                return Val.ofErr("#VALUE!");
            }
            if (cond) {
                return args.get(1);
            }
            return args.size() >= 3 ? args.get(2) : Val.ofBool(false);
        }

        private Val fnIfError(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            return args.get(0).isErr() ? args.get(1) : args.get(0);
        }

        private Val fnIfNa(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            Val v = args.get(0);
            return (v.isErr() && "#N/A".equals(v.str)) ? args.get(1) : v;
        }

        private Val fnIfs(List<Val> args) {
            for (int i = 0; i + 1 < args.size(); i += 2) {
                Val condVal = args.get(i);
                if (condVal.isErr()) {
                    return condVal;
                }
                Boolean b = toBoolean(condVal);
                if (b == null) {
                    return Val.ofErr("#VALUE!");
                }
                if (b) {
                    return args.get(i + 1);
                }
            }
            return Val.ofErr("#N/A");
        }

        private Val fnSwitch(List<Val> args) {
            if (args.size() < 3) {
                return Val.ofErr("#VALUE!");
            }
            Val target = args.get(0);
            if (target.isErr()) {
                return target;
            }
            int i = 1;
            while (i + 1 < args.size()) {
                if (valsEqual(target, args.get(i))) {
                    return args.get(i + 1);
                }
                i += 2;
            }
            return i < args.size() ? args.get(i) : Val.ofErr("#N/A");
        }

        private Val fnAnd(List<Val> args) {
            boolean result = true;
            for (Val a : args) {
                if (a.isErr()) {
                    return a;
                }
                Boolean b = toBoolean(a);
                if (b != null && !b) {
                    result = false;
                }
            }
            return Val.ofBool(result);
        }

        private Val fnOr(List<Val> args) {
            boolean result = false;
            for (Val a : args) {
                if (a.isErr()) {
                    return a;
                }
                Boolean b = toBoolean(a);
                if (b != null && b) {
                    result = true;
                }
            }
            return Val.ofBool(result);
        }

        private Val fnNot(List<Val> args) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            Boolean b = toBoolean(args.get(0));
            return b == null ? Val.ofErr("#VALUE!") : Val.ofBool(!b);
        }

        private Val fnXor(List<Val> args) {
            int trueCount = 0;
            for (Val a : args) {
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.isErr()) {
                            return cell;
                        }
                        Boolean b = toBoolean(cell);
                        if (b != null && b) {
                            trueCount++;
                        }
                    }
                } else {
                    if (a.isErr()) {
                        return a;
                    }
                    Boolean b = toBoolean(a);
                    if (b != null && b) {
                        trueCount++;
                    }
                }
            }
            return Val.ofBool((trueCount & 1) == 1);
        }

        private Val fnVlookup(List<Val> args) {
            if (args.size() < 3 || args.get(1).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            Val needle = args.get(0);
            if (needle.isErr()) {
                return needle;
            }
            RangeRef table = args.get(1).range;
            BigDecimal colIdxD = toDecimal(args.get(2));
            if (colIdxD == null) {
                return Val.ofErr("#VALUE!");
            }
            int colIdx = floor(colIdxD).intValueExact();
            if (colIdx < 1 || table.c1 + colIdx - 1 > table.c2) {
                return Val.ofErr("#REF!");
            }
            boolean approx = args.size() < 4 || Boolean.TRUE.equals(toBoolean(args.get(3)));
            if (!approx) {
                for (int r = table.r1; r <= table.r2; r++) {
                    Val cell = lookup.cellValue(table.sheet, r, table.c1);
                    if (valsEqual(needle, cell)) {
                        return lookup.cellValue(table.sheet, r, table.c1 + colIdx - 1);
                    }
                }
                return Val.ofErr("#N/A");
            }
            int bestRow = -1;
            for (int r = table.r1; r <= table.r2; r++) {
                Val cell = lookup.cellValue(table.sheet, r, table.c1);
                if (cell.kind == ValKind.EMPTY) {
                    continue;
                }
                int cmp = compareVals(cell, needle);
                if (cmp <= 0) {
                    bestRow = r;
                } else {
                    break;
                }
            }
            return bestRow < 0 ? Val.ofErr("#N/A") : lookup.cellValue(table.sheet, bestRow, table.c1 + colIdx - 1);
        }

        private Val fnHlookup(List<Val> args) {
            if (args.size() < 3 || args.get(1).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            Val needle = args.get(0);
            if (needle.isErr()) {
                return needle;
            }
            RangeRef table = args.get(1).range;
            BigDecimal rowIdxD = toDecimal(args.get(2));
            if (rowIdxD == null) {
                return Val.ofErr("#VALUE!");
            }
            int rowIdx = floor(rowIdxD).intValueExact();
            if (rowIdx < 1 || table.r1 + rowIdx - 1 > table.r2) {
                return Val.ofErr("#REF!");
            }
            boolean approx = args.size() < 4 || Boolean.TRUE.equals(toBoolean(args.get(3)));
            if (!approx) {
                for (int c = table.c1; c <= table.c2; c++) {
                    Val cell = lookup.cellValue(table.sheet, table.r1, c);
                    if (valsEqual(needle, cell)) {
                        return lookup.cellValue(table.sheet, table.r1 + rowIdx - 1, c);
                    }
                }
                return Val.ofErr("#N/A");
            }
            int bestCol = -1;
            for (int c = table.c1; c <= table.c2; c++) {
                Val cell = lookup.cellValue(table.sheet, table.r1, c);
                if (cell.kind == ValKind.EMPTY) {
                    continue;
                }
                if (compareVals(cell, needle) <= 0) {
                    bestCol = c;
                } else {
                    break;
                }
            }
            return bestCol < 0 ? Val.ofErr("#N/A") : lookup.cellValue(table.sheet, table.r1 + rowIdx - 1, bestCol);
        }

        private Val fnMatch(List<Val> args) {
            if (args.size() < 2 || args.get(1).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            Val needle = args.get(0);
            if (needle.isErr()) {
                return needle;
            }
            RangeRef r = args.get(1).range;
            int matchType = 1;
            if (args.size() >= 3 && args.get(2).kind != ValKind.EMPTY) {
                BigDecimal mt = toDecimal(args.get(2));
                if (mt != null) {
                    matchType = floor(mt).intValueExact();
                }
            }
            List<Val> cells = expandRange(r);
            if (matchType == 0) {
                for (int i = 0; i < cells.size(); i++) {
                    if (valsEqual(needle, cells.get(i))) {
                        return Val.ofNum(i + 1);
                    }
                }
                return Val.ofErr("#N/A");
            }
            int best = -1;
            for (int i = 0; i < cells.size(); i++) {
                int cmp = compareVals(cells.get(i), needle);
                if (matchType > 0 ? cmp <= 0 : cmp >= 0) {
                    best = i + 1;
                }
            }
            return best < 0 ? Val.ofErr("#N/A") : Val.ofNum(best);
        }

        private Val fnIndex(List<Val> args) {
            if (args.size() < 2 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            RangeRef r = args.get(0).range;
            BigDecimal rowD = toDecimal(args.get(1));
            if (rowD == null) {
                return Val.ofErr("#VALUE!");
            }
            int rowIdx = floor(rowD).intValueExact();
            int colIdx = 1;
            if (args.size() >= 3 && args.get(2).kind != ValKind.EMPTY) {
                BigDecimal colD = toDecimal(args.get(2));
                if (colD == null) {
                    return Val.ofErr("#VALUE!");
                }
                colIdx = floor(colD).intValueExact();
            }
            if (r.r1 == r.r2 && args.size() == 2) {
                colIdx = rowIdx;
                rowIdx = 1;
            }
            int targetRow = r.r1 + rowIdx - 1;
            int targetCol = r.c1 + colIdx - 1;
            if (targetRow < r.r1 || targetRow > r.r2 || targetCol < r.c1 || targetCol > r.c2) {
                return Val.ofErr("#REF!");
            }
            return lookup.cellValue(r.sheet, targetRow, targetCol);
        }

        private Val fnXlookup(List<Val> args) {
            if (args.size() < 3 || args.get(1).kind != ValKind.RANGE || args.get(2).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            Val needle = args.get(0);
            if (needle.isErr()) {
                return needle;
            }
            List<Val> keys = expandRange(args.get(1).range);
            List<Val> rets = expandRange(args.get(2).range);
            int n = Math.min(keys.size(), rets.size());
            for (int i = 0; i < n; i++) {
                if (valsEqual(needle, keys.get(i))) {
                    return rets.get(i);
                }
            }
            return args.size() >= 4 && args.get(3).kind != ValKind.EMPTY ? args.get(3) : Val.ofErr("#N/A");
        }

        private Val fnXmatch(List<Val> args) {
            if (args.size() < 2 || args.get(1).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            Val needle = args.get(0);
            if (needle.isErr()) {
                return needle;
            }
            List<Val> keys = expandRange(args.get(1).range);
            for (int i = 0; i < keys.size(); i++) {
                if (valsEqual(needle, keys.get(i))) {
                    return Val.ofNum(i + 1);
                }
            }
            return Val.ofErr("#N/A");
        }

        private Val fnSumIf(List<Val> args) {
            if (args.size() < 2 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            List<Val> critCells = expandRange(args.get(0).range);
            Val crit = args.get(1);
            List<Val> sumCells = args.size() >= 3 && args.get(2).kind == ValKind.RANGE
                    ? expandRange(args.get(2).range)
                    : critCells;
            BigDecimal sum = BigDecimal.ZERO;
            boolean hasMoney = false;
            int n = Math.min(critCells.size(), sumCells.size());
            for (int i = 0; i < n; i++) {
                if (matchesCriteria(critCells.get(i), crit) && sumCells.get(i).kind == ValKind.NUMBER) {
                    sum = sum.add(sumCells.get(i).decimalValue());
                    if (sumCells.get(i).money) {
                        hasMoney = true;
                    }
                }
            }
            return Val.ofDec(sum, hasMoney);
        }

        private Val fnCountIf(List<Val> args) {
            if (args.size() < 2 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            List<Val> cells = expandRange(args.get(0).range);
            Val crit = args.get(1);
            int count = 0;
            for (Val c : cells) {
                if (matchesCriteria(c, crit)) {
                    count++;
                }
            }
            return Val.ofNum(count);
        }

        private Val fnAverageIf(List<Val> args) {
            if (args.size() < 2 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            List<Val> critCells = expandRange(args.get(0).range);
            Val crit = args.get(1);
            List<Val> avgCells = args.size() >= 3 && args.get(2).kind == ValKind.RANGE
                    ? expandRange(args.get(2).range)
                    : critCells;
            BigDecimal sum = BigDecimal.ZERO;
            boolean hasMoney = false;
            int count = 0;
            int n = Math.min(critCells.size(), avgCells.size());
            for (int i = 0; i < n; i++) {
                if (matchesCriteria(critCells.get(i), crit) && avgCells.get(i).kind == ValKind.NUMBER) {
                    sum = sum.add(avgCells.get(i).decimalValue());
                    if (avgCells.get(i).money) {
                        hasMoney = true;
                    }
                    count++;
                }
            }
            return count == 0 ? Val.ofErr("#DIV/0!") : divideExactOrDecimal(sum, BigDecimal.valueOf(count), hasMoney);
        }

        private List<BigDecimal> filterIfsDecimals(List<Val> args, boolean[] hasMoney) {
            List<Val> target = expandRange(args.get(0).range);
            int pairs = (args.size() - 1) / 2;
            List<List<Val>> critRanges = new ArrayList<>(pairs);
            List<Val> crits = new ArrayList<>(pairs);
            for (int p = 0; p < pairs; p++) {
                critRanges.add(expandRange(args.get(1 + p * 2).range));
                crits.add(args.get(2 + p * 2));
            }
            List<BigDecimal> matched = new ArrayList<>();
            for (int i = 0; i < target.size(); i++) {
                boolean ok = true;
                for (int p = 0; p < pairs; p++) {
                    List<Val> cr = critRanges.get(p);
                    Val cell = i < cr.size() ? cr.get(i) : Val.EMPTY;
                    if (!matchesCriteria(cell, crits.get(p))) {
                        ok = false;
                        break;
                    }
                }
                if (ok && target.get(i).kind == ValKind.NUMBER) {
                    matched.add(target.get(i).decimalValue());
                    if (target.get(i).money) {
                        hasMoney[0] = true;
                    }
                }
            }
            return matched;
        }

        private Val fnSumIfs(List<Val> args) {
            if (args.size() < 3 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            boolean[] hasMoney = new boolean[1];
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal bd : filterIfsDecimals(args, hasMoney)) {
                sum = sum.add(bd);
            }
            return Val.ofDec(sum, hasMoney[0]);
        }

        private Val fnCountIfs(List<Val> args) {
            if (args.size() < 2 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            int pairs = args.size() / 2;
            List<List<Val>> critRanges = new ArrayList<>(pairs);
            List<Val> crits = new ArrayList<>(pairs);
            for (int p = 0; p < pairs; p++) {
                critRanges.add(expandRange(args.get(p * 2).range));
                crits.add(args.get(p * 2 + 1));
            }
            int n = critRanges.get(0).size();
            int count = 0;
            for (int i = 0; i < n; i++) {
                boolean ok = true;
                for (int p = 0; p < pairs; p++) {
                    List<Val> cr = critRanges.get(p);
                    Val cell = i < cr.size() ? cr.get(i) : Val.EMPTY;
                    if (!matchesCriteria(cell, crits.get(p))) {
                        ok = false;
                        break;
                    }
                }
                if (ok) {
                    count++;
                }
            }
            return Val.ofNum(count);
        }

        private Val fnAverageIfs(List<Val> args) {
            if (args.size() < 3 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            boolean[] hasMoney = new boolean[1];
            List<BigDecimal> vals = filterIfsDecimals(args, hasMoney);
            if (vals.isEmpty()) {
                return Val.ofErr("#DIV/0!");
            }
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal bd : vals) {
                sum = sum.add(bd);
            }
            return divideExactOrDecimal(sum, BigDecimal.valueOf(vals.size()), hasMoney[0]);
        }

        private Val fnMaxMinIfs(List<Val> args, boolean isMax) {
            if (args.size() < 3 || args.get(0).kind != ValKind.RANGE) {
                return Val.ofErr("#VALUE!");
            }
            boolean[] hasMoney = new boolean[1];
            List<BigDecimal> vals = filterIfsDecimals(args, hasMoney);
            if (vals.isEmpty()) {
                return Val.ofDec(BigDecimal.ZERO, hasMoney[0]);
            }
            BigDecimal best = vals.get(0);
            for (BigDecimal bd : vals) {
                if (isMax ? bd.compareTo(best) > 0 : bd.compareTo(best) < 0) {
                    best = bd;
                }
            }
            return Val.ofDec(best, hasMoney[0]);
        }

        private Val fnConcat(List<Val> args) {
            StringBuilder sb = new StringBuilder();
            for (Val a : args) {
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.isErr()) {
                            return cell;
                        }
                        sb.append(cell.toDisplayText());
                    }
                } else {
                    if (a.isErr()) {
                        return a;
                    }
                    sb.append(a.toDisplayText());
                }
            }
            return Val.ofStr(sb.toString());
        }

        private Val fnTextJoin(List<Val> args) {
            if (args.size() < 3) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            String delim = args.get(0).toDisplayText();
            boolean ignoreEmpty = Boolean.TRUE.equals(toBoolean(args.get(1)));
            List<String> parts = new ArrayList<>();
            for (int i = 2; i < args.size(); i++) {
                Val a = args.get(i);
                if (a.kind == ValKind.RANGE) {
                    for (Val cell : expandRange(a.range)) {
                        if (cell.isErr()) {
                            return cell;
                        }
                        String s = cell.toDisplayText();
                        if (!ignoreEmpty || !s.isEmpty()) {
                            parts.add(s);
                        }
                    }
                } else {
                    if (a.isErr()) {
                        return a;
                    }
                    String s = a.toDisplayText();
                    if (!ignoreEmpty || !s.isEmpty()) {
                        parts.add(s);
                    }
                }
            }
            return Val.ofStr(String.join(delim, parts));
        }

        private Val fnTextBeforeAfter(List<Val> args, boolean before) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            if (args.get(0).isErr()) {
                return args.get(0);
            }
            if (args.get(1).isErr()) {
                return args.get(1);
            }
            String text = args.get(0).toDisplayText();
            String delim = args.get(1).toDisplayText();
            if (delim.isEmpty()) {
                return before ? Val.ofStr("") : Val.ofStr(text);
            }
            int idx = text.indexOf(delim);
            if (idx < 0) {
                return Val.ofErr("#N/A");
            }
            return before ? Val.ofStr(text.substring(0, idx)) : Val.ofStr(text.substring(idx + delim.length()));
        }

        private Val fnDate(List<Val> args) {
            if (args.size() < 3) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal yd = toDecimal(args.get(0));
            BigDecimal md = toDecimal(args.get(1));
            BigDecimal dd = toDecimal(args.get(2));
            if (yd == null || md == null || dd == null) {
                return Val.ofErr("#VALUE!");
            }
            int y = floor(yd).intValueExact();
            int m = floor(md).intValueExact();
            int d = floor(dd).intValueExact();
            if (y >= 0 && y < 1900) {
                y += 1900;
            }
            LocalDate date = LocalDate.of(y, 1, 1).plusMonths((long) m - 1).plusDays((long) d - 1);
            return Val.ofNum(XlsxFormatUtil.localDateToSerial(date, false));
        }

        private Val fnDatePart(List<Val> args, int part) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s = toDecimal(args.get(0));
            if (s == null) {
                return Val.ofErr("#VALUE!");
            }
            LocalDate d = XlsxFormatUtil.serialToLocalDate(s, false);
            if (d == null) {
                return Val.ofErr("#NUM!");
            }
            return switch (part) {
                case 0 -> Val.ofNum(d.getYear());
                case 1 -> Val.ofNum(d.getMonthValue());
                default -> Val.ofNum(d.getDayOfMonth());
            };
        }

        private Val fnEomonth(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s = toDecimal(args.get(0));
            BigDecimal m = toDecimal(args.get(1));
            if (s == null || m == null) {
                return Val.ofErr("#VALUE!");
            }
            LocalDate d = XlsxFormatUtil.serialToLocalDate(s, false);
            if (d == null) {
                return Val.ofErr("#NUM!");
            }
            LocalDate shifted = d.plusMonths(floor(m).longValueExact());
            LocalDate eom = shifted.withDayOfMonth(shifted.lengthOfMonth());
            return Val.ofNum(XlsxFormatUtil.localDateToSerial(eom, false));
        }

        private Val fnEdate(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s = toDecimal(args.get(0));
            BigDecimal m = toDecimal(args.get(1));
            if (s == null || m == null) {
                return Val.ofErr("#VALUE!");
            }
            LocalDate d = XlsxFormatUtil.serialToLocalDate(s, false);
            if (d == null) {
                return Val.ofErr("#NUM!");
            }
            LocalDate shifted = d.plusMonths(floor(m).longValueExact());
            return Val.ofNum(XlsxFormatUtil.localDateToSerial(shifted, false));
        }

        private Val fnDays(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal end = toDecimal(args.get(0));
            BigDecimal start = toDecimal(args.get(1));
            if (end == null || start == null) {
                return Val.ofErr("#VALUE!");
            }
            return Val.ofDec(floor(end).subtract(floor(start)));
        }

        private Val fnYearfrac(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s1 = toDecimal(args.get(0));
            BigDecimal s2 = toDecimal(args.get(1));
            if (s1 == null || s2 == null) {
                return Val.ofErr("#VALUE!");
            }
            int basis = 0;
            if (args.size() >= 3 && args.get(2).kind != ValKind.EMPTY) {
                BigDecimal b = toDecimal(args.get(2));
                if (b == null) {
                    return Val.ofErr("#VALUE!");
                }
                basis = floor(b).intValueExact();
            }
            LocalDate d1 = XlsxFormatUtil.serialToLocalDate(s1, false);
            LocalDate d2 = XlsxFormatUtil.serialToLocalDate(s2, false);
            if (d1 == null || d2 == null) {
                return Val.ofErr("#NUM!");
            }
            if (d1.isAfter(d2)) {
                LocalDate tmp = d1;
                d1 = d2;
                d2 = tmp;
            }
            long actualDays = ChronoUnit.DAYS.between(d1, d2);
            return switch (basis) {
                case 0 -> {
                    int day1 = d1.getDayOfMonth();
                    int day2 = d2.getDayOfMonth();
                    if (day1 == 31 || (d1.getMonthValue() == 2 && day1 == d1.lengthOfMonth())) {
                        day1 = 30;
                    }
                    if (day2 == 31 && day1 >= 30) {
                        day2 = 30;
                    }
                    long days360 = (d2.getYear() - d1.getYear()) * 360L
                            + (d2.getMonthValue() - d1.getMonthValue()) * 30L
                            + (day2 - day1);
                    yield divideExactOrDecimal(BigDecimal.valueOf(days360), BigDecimal.valueOf(360), false);
                }
                case 1 -> {
                    long yearDays = d1.isLeapYear() ? 366 : 365;
                    yield divideExactOrDecimal(BigDecimal.valueOf(actualDays), BigDecimal.valueOf(yearDays), false);
                }
                case 2 -> divideExactOrDecimal(BigDecimal.valueOf(actualDays), BigDecimal.valueOf(360), false);
                case 3 -> divideExactOrDecimal(BigDecimal.valueOf(actualDays), BigDecimal.valueOf(365), false);
                case 4 -> {
                    int day1 = Math.min(d1.getDayOfMonth(), 30);
                    int day2 = Math.min(d2.getDayOfMonth(), 30);
                    long days360 = (d2.getYear() - d1.getYear()) * 360L
                            + (d2.getMonthValue() - d1.getMonthValue()) * 30L
                            + (day2 - day1);
                    yield divideExactOrDecimal(BigDecimal.valueOf(days360), BigDecimal.valueOf(360), false);
                }
                default -> Val.ofErr("#NUM!");
            };
        }

        private Val fnNetworkdays(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s1 = toDecimal(args.get(0));
            BigDecimal s2 = toDecimal(args.get(1));
            if (s1 == null || s2 == null) {
                return Val.ofErr("#VALUE!");
            }
            LocalDate d1 = XlsxFormatUtil.serialToLocalDate(s1, false);
            LocalDate d2 = XlsxFormatUtil.serialToLocalDate(s2, false);
            if (d1 == null || d2 == null) {
                return Val.ofErr("#NUM!");
            }
            int sign = 1;
            if (d1.isAfter(d2)) {
                sign = -1;
                LocalDate tmp = d1;
                d1 = d2;
                d2 = tmp;
            }
            int count = 0;
            for (LocalDate cur = d1; !cur.isAfter(d2); cur = cur.plusDays(1)) {
                DayOfWeek dow = cur.getDayOfWeek();
                if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) {
                    count++;
                }
            }
            return Val.ofNum(count * sign);
        }

        private Val fnIsoWeekNum(List<Val> args) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s = toDecimal(args.get(0));
            if (s == null) {
                return Val.ofErr("#VALUE!");
            }
            LocalDate d = XlsxFormatUtil.serialToLocalDate(s, false);
            if (d == null) {
                return Val.ofErr("#NUM!");
            }
            return Val.ofNum(d.get(WeekFields.ISO.weekOfWeekBasedYear()));
        }

        private Val fnWeekday(List<Val> args) {
            if (args.isEmpty()) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal s = toDecimal(args.get(0));
            if (s == null) {
                return Val.ofErr("#VALUE!");
            }
            int returnType = 1;
            if (args.size() >= 2 && args.get(1).kind != ValKind.EMPTY) {
                BigDecimal rt = toDecimal(args.get(1));
                if (rt == null) {
                    return Val.ofErr("#VALUE!");
                }
                returnType = floor(rt).intValueExact();
            }
            LocalDate d = XlsxFormatUtil.serialToLocalDate(s, false);
            if (d == null) {
                return Val.ofErr("#NUM!");
            }
            int iso = d.getDayOfWeek().getValue(); // Mon=1..Sun=7
            return switch (returnType) {
                case 1 -> Val.ofNum(iso == 7 ? 1 : iso + 1);
                case 2 -> Val.ofNum(iso);
                case 3 -> Val.ofNum(iso - 1);
                default -> Val.ofErr("#NUM!");
            };
        }

        private Val fnStatVar(List<Val> args, boolean sample, boolean sqrt) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            int n = nums.size();
            if (n == 0 || (sample && n < 2)) {
                return Val.ofErr("#DIV/0!");
            }
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal bd : nums) {
                sum = sum.add(bd);
            }
            BigDecimal mean = sum.divide(BigDecimal.valueOf(n), DECIMAL_DIV_MC);
            BigDecimal sumSq = BigDecimal.ZERO;
            for (BigDecimal bd : nums) {
                BigDecimal diff = bd.subtract(mean);
                sumSq = sumSq.add(diff.multiply(diff, DECIMAL_DIV_MC), DECIMAL_DIV_MC);
            }
            BigDecimal denom = BigDecimal.valueOf(sample ? (n - 1) : n);
            BigDecimal var = sumSq.divide(denom, DECIMAL_DIV_MC);
            BigDecimal res = sqrt ? var.sqrt(DECIMAL_DIV_MC) : var;
            return Val.ofDec(res, hasMoney[0]).asRounded();
        }

        private Val fnMedian(List<Val> args) {
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(args, nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            if (nums.isEmpty()) {
                return Val.ofErr("#NUM!");
            }
            nums.sort(BigDecimal::compareTo);
            int n = nums.size();
            if (n % 2 == 1) {
                return Val.ofDec(nums.get(n / 2), hasMoney[0]);
            }
            BigDecimal midSum = nums.get(n / 2 - 1).add(nums.get(n / 2));
            return divideExactOrDecimal(midSum, BigDecimal.valueOf(2), hasMoney[0]);
        }

        private Val fnPercentileInc(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(List.of(args.get(0)), nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            BigDecimal k = toDecimal(args.get(1));
            if (k == null || k.compareTo(BigDecimal.ZERO) < 0 || k.compareTo(BigDecimal.ONE) > 0 || nums.isEmpty()) {
                return Val.ofErr("#NUM!");
            }
            nums.sort(BigDecimal::compareTo);
            BigDecimal idx = k.multiply(BigDecimal.valueOf(nums.size() - 1));
            int lo = idx.setScale(0, RoundingMode.FLOOR).intValueExact();
            int hi = idx.setScale(0, RoundingMode.CEILING).intValueExact();
            BigDecimal frac = idx.subtract(BigDecimal.valueOf(lo));
            BigDecimal loVal = nums.get(lo);
            BigDecimal hiVal = nums.get(hi);
            BigDecimal res = loVal.add(frac.multiply(hiVal.subtract(loVal)));
            return Val.ofDec(res, hasMoney[0]);
        }

        private Val fnQuartileInc(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal q = toDecimal(args.get(1));
            if (q == null || q.compareTo(BigDecimal.ZERO) < 0 || q.compareTo(BigDecimal.valueOf(4)) > 0) {
                return Val.ofErr("#NUM!");
            }
            BigDecimal qInt = q.setScale(0, RoundingMode.FLOOR);
            return fnPercentileInc(List.of(args.get(0), Val.ofDec(qInt.divide(BigDecimal.valueOf(4)))));
        }

        private Val fnRankEq(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal val = toDecimal(args.get(0));
            if (val == null) {
                return Val.ofErr("#VALUE!");
            }
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(List.of(args.get(1)), nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            BigDecimal orderArg = args.size() >= 3 ? toDecimal(args.get(2)) : null;
            boolean asc = orderArg != null && orderArg.signum() != 0;
            int rank = 1;
            boolean found = false;
            for (BigDecimal bd : nums) {
                int cmp = bd.compareTo(val);
                if (cmp == 0) {
                    found = true;
                } else if (asc ? cmp < 0 : cmp > 0) {
                    rank++;
                }
            }
            return found ? Val.ofDec(BigDecimal.valueOf(rank)) : Val.ofErr("#N/A");
        }

        private Val fnSmallLarge(List<Val> args, boolean small) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(List.of(args.get(0)), nums, hasMoney, false);
            if (err != null) {
                return err;
            }
            BigDecimal kd = toDecimal(args.get(1));
            if (kd == null) {
                return Val.ofErr("#VALUE!");
            }
            int k = kd.setScale(0, RoundingMode.FLOOR).intValue();
            if (k < 1 || k > nums.size()) {
                return Val.ofErr("#NUM!");
            }
            nums.sort(BigDecimal::compareTo);
            return Val.ofDec(small ? nums.get(k - 1) : nums.get(nums.size() - k), hasMoney[0]);
        }

        private Val fnSubtotal(List<Val> args) {
            if (args.size() < 2) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal fnNumD = toDecimal(args.get(0));
            if (fnNumD == null) {
                return Val.ofErr("#VALUE!");
            }
            int fnNum = floor(fnNumD).intValueExact();
            int base = fnNum > 100 ? fnNum - 100 : fnNum;
            List<Val> rest = args.subList(1, args.size());
            return switch (base) {
                case 1 -> fnAverage(rest);
                case 2 -> fnCount(rest);
                case 3 -> fnCountA(rest);
                case 4 -> fnMax(rest);
                case 5 -> fnMin(rest);
                case 7 -> fnStatVar(rest, true, true);
                case 8 -> fnStatVar(rest, false, true);
                case 9 -> fnSum(rest);
                case 10 -> fnStatVar(rest, true, false);
                case 11 -> fnStatVar(rest, false, false);
                default -> Val.ofErr("#VALUE!");
            };
        }

        private Val fnAggregate(List<Val> args) {
            if (args.size() < 3) {
                return Val.ofErr("#VALUE!");
            }
            BigDecimal fnNumD = toDecimal(args.get(0));
            BigDecimal optD = toDecimal(args.get(1));
            if (fnNumD == null || optD == null) {
                return Val.ofErr("#VALUE!");
            }
            int fnNum = floor(fnNumD).intValueExact();
            int opt = floor(optD).intValueExact();
            boolean skipErr = opt == 2 || opt == 3 || opt == 6 || opt == 7;
            List<Val> rest = args.subList(2, args.size());
            List<BigDecimal> nums = new ArrayList<>();
            boolean[] hasMoney = new boolean[1];
            Val err = collectDecimals(rest, nums, hasMoney, skipErr);
            if (err != null) {
                return err;
            }
            return switch (fnNum) {
                case 1 -> {
                    if (nums.isEmpty()) {
                        yield Val.ofErr("#DIV/0!");
                    }
                    BigDecimal s = BigDecimal.ZERO;
                    for (BigDecimal bd : nums) {
                        s = s.add(bd);
                    }
                    yield divideExactOrDecimal(s, BigDecimal.valueOf(nums.size()), hasMoney[0]);
                }
                case 2 -> Val.ofDec(BigDecimal.valueOf(nums.size()));
                case 4 -> {
                    if (nums.isEmpty()) {
                        yield Val.ofDec(BigDecimal.ZERO, hasMoney[0]);
                    }
                    BigDecimal best = nums.get(0);
                    for (BigDecimal bd : nums) {
                        if (bd.compareTo(best) > 0) {
                            best = bd;
                        }
                    }
                    yield Val.ofDec(best, hasMoney[0]);
                }
                case 5 -> {
                    if (nums.isEmpty()) {
                        yield Val.ofDec(BigDecimal.ZERO, hasMoney[0]);
                    }
                    BigDecimal best = nums.get(0);
                    for (BigDecimal bd : nums) {
                        if (bd.compareTo(best) < 0) {
                            best = bd;
                        }
                    }
                    yield Val.ofDec(best, hasMoney[0]);
                }
                case 9 -> {
                    BigDecimal s = BigDecimal.ZERO;
                    for (BigDecimal bd : nums) {
                        s = s.add(bd);
                    }
                    yield Val.ofDec(s, hasMoney[0]);
                }
                default -> Val.ofErr("#VALUE!");
            };
        }

        private Val evalArith(TokKind op, Val left, Val right) {
            if (left.isErr()) {
                return left;
            }
            if (right.isErr()) {
                return right;
            }
            BigDecimal a = toDecimal(left);
            BigDecimal b = toDecimal(right);
            if (a == null || b == null) {
                return Val.ofErr("#VALUE!");
            }
            boolean money = left.money || right.money;
            return switch (op) {
                case PLUS -> Val.ofDec(a.add(b), money);
                case MINUS -> Val.ofDec(a.subtract(b), money);
                case STAR -> Val.ofDec(a.multiply(b), money);
                case SLASH -> divideExactOrDecimal(a, b, money);
                case CARET -> evalPow(a, b, money);
                default -> Val.ofErr("#VALUE!");
            };
        }

        private Val evalComparison(TokKind op, Val left, Val right) {
            if (left.isErr()) {
                return left;
            }
            if (right.isErr()) {
                return right;
            }
            int cmp = compareVals(left, right);
            Val result = switch (op) {
                case EQ -> Val.ofBool(cmp == 0);
                case NE -> Val.ofBool(cmp != 0);
                case LT -> Val.ofBool(cmp < 0);
                case LE -> Val.ofBool(cmp <= 0);
                case GT -> Val.ofBool(cmp > 0);
                case GE -> Val.ofBool(cmp >= 0);
                default -> Val.ofErr("#VALUE!");
            };
            return result.withMoney(left.money || right.money);
        }

        private static BigDecimal toDecimal(Val v) {
            return switch (v.kind) {
                case NUMBER -> v.decimalValue();
                case EMPTY -> BigDecimal.ZERO;
                case BOOLEAN -> v.bool ? BigDecimal.ONE : BigDecimal.ZERO;
                case STRING -> XlsxFormatUtil.tryParseDecimal(v.str);
                default -> null;
            };
        }

        private static BigDecimal floor(BigDecimal value) {
            return value.setScale(0, RoundingMode.FLOOR);
        }

        private static Boolean toBoolean(Val v) {
            return switch (v.kind) {
                case BOOLEAN -> v.bool;
                case NUMBER -> v.dec.signum() != 0;
                case EMPTY -> false;
                case STRING -> v.str.equalsIgnoreCase("TRUE") ? Boolean.TRUE
                        : (v.str.equalsIgnoreCase("FALSE") ? Boolean.FALSE : null);
                default -> null;
            };
        }


        private static boolean valsEqual(Val a, Val b) {
            return compareVals(a, b) == 0;
        }

        private static int compareVals(Val a, Val b) {
            if (a.kind == ValKind.EMPTY && b.kind == ValKind.EMPTY) {
                return 0;
            }
            if (a.kind == ValKind.NUMBER && b.kind == ValKind.NUMBER) {
                return a.decimalValue().compareTo(b.decimalValue());
            }
            if (a.kind == ValKind.STRING && b.kind == ValKind.STRING) {
                return a.str.compareToIgnoreCase(b.str);
            }
            if (a.kind == ValKind.BOOLEAN && b.kind == ValKind.BOOLEAN) {
                return Boolean.compare(a.bool, b.bool);
            }
            if (a.kind == ValKind.EMPTY) {
                if (b.kind == ValKind.NUMBER) {
                    return -b.dec.signum();
                }
                if (b.kind == ValKind.STRING) {
                    return "".compareToIgnoreCase(b.str);
                }
            }
            if (b.kind == ValKind.EMPTY) {
                if (a.kind == ValKind.NUMBER) {
                    return a.dec.signum();
                }
                if (a.kind == ValKind.STRING) {
                    return a.str.compareToIgnoreCase("");
                }
            }
            return Integer.compare(typeRank(a.kind), typeRank(b.kind));
        }

        private static int typeRank(ValKind k) {
            return switch (k) {
                case EMPTY -> 0;
                case NUMBER -> 1;
                case STRING -> 2;
                case BOOLEAN -> 3;
                default -> 4;
            };
        }

        private static boolean matchesCriteria(Val cell, Val crit) {
            if (crit.kind == ValKind.NUMBER) {
                return cell.kind == ValKind.NUMBER
                        && cell.decimalValue().compareTo(crit.decimalValue()) == 0;
            }
            if (crit.kind == ValKind.BOOLEAN) {
                return cell.kind == ValKind.BOOLEAN && cell.bool == crit.bool;
            }
            String s = crit.toDisplayText();
            String op = "=";
            String rhs = s;
            if (s.startsWith(">=") || s.startsWith("<=") || s.startsWith("<>")) {
                op = s.substring(0, 2);
                rhs = s.substring(2);
            } else if (s.startsWith(">") || s.startsWith("<") || s.startsWith("=")) {
                op = s.substring(0, 1);
                rhs = s.substring(1);
            }
            BigDecimal rhsDec = XlsxFormatUtil.tryParseDecimal(rhs);
            if (rhsDec != null && cell.kind == ValKind.NUMBER) {
                int cmp = cell.decimalValue().compareTo(rhsDec);
                return switch (op) {
                    case "=" -> cmp == 0;
                    case "<>" -> cmp != 0;
                    case ">" -> cmp > 0;
                    case ">=" -> cmp >= 0;
                    case "<" -> cmp < 0;
                    case "<=" -> cmp <= 0;
                    default -> false;
                };
            }
            if (rhsDec != null && (op.equals(">") || op.equals(">=") || op.equals("<") || op.equals("<="))) {
                return false;
            }
            if (op.equals("=") || op.equals("<>")) {
                boolean matched;
                if (rhs.indexOf('*') >= 0 || rhs.indexOf('?') >= 0) {
                    matched = cell.kind == ValKind.STRING && wildcardMatch(cell.str, rhs);
                } else if (rhs.isEmpty()) {
                    matched = cell.kind == ValKind.EMPTY || (cell.kind == ValKind.STRING && cell.str.isEmpty());
                } else {
                    matched = cell.kind == ValKind.STRING && cell.str.equalsIgnoreCase(rhs);
                }
                return op.equals("=") ? matched : !matched;
            }
            if (cell.kind == ValKind.STRING) {
                int cmp = cell.str.compareToIgnoreCase(rhs);
                return switch (op) {
                    case ">" -> cmp > 0;
                    case ">=" -> cmp >= 0;
                    case "<" -> cmp < 0;
                    case "<=" -> cmp <= 0;
                    default -> false;
                };
            }
            return false;
        }

        private static boolean wildcardMatch(String text, String pattern) {
            StringBuilder regex = new StringBuilder("^");
            for (int i = 0; i < pattern.length(); i++) {
                char c = pattern.charAt(i);
                if (c == '~' && i + 1 < pattern.length()) {
                    regex.append(Pattern.quote(String.valueOf(pattern.charAt(++i))));
                } else if (c == '*') {
                    regex.append(".*");
                } else if (c == '?') {
                    regex.append('.');
                } else {
                    regex.append(Pattern.quote(String.valueOf(c)));
                }
            }
            regex.append('$');
            return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(text).matches();
        }

        private static List<Tok> tokenize(String s) {
            List<Tok> out = new ArrayList<>();
            int i = 0;
            int n = s.length();
            if (n > 0 && s.charAt(0) == '=') {
                i = 1;
            }
            while (i < n) {
                char ch = s.charAt(i);
                if (Character.isWhitespace(ch)) {
                    i++;
                    continue;
                }
                if (ch == '"') {
                    StringBuilder sb = new StringBuilder();
                    i++;
                    while (i < n) {
                        char c = s.charAt(i++);
                        if (c == '"') {
                            if (i < n && s.charAt(i) == '"') {
                                sb.append('"');
                                i++;
                            } else {
                                break;
                            }
                        } else {
                            sb.append(c);
                        }
                    }
                    out.add(new Tok(TokKind.STR, sb.toString()));
                    continue;
                }
                if (ch == '\'') {
                    StringBuilder sb = new StringBuilder();
                    i++;
                    while (i < n) {
                        char c = s.charAt(i++);
                        if (c == '\'') {
                            if (i < n && s.charAt(i) == '\'') {
                                sb.append('\'');
                                i++;
                            } else {
                                break;
                            }
                        } else {
                            sb.append(c);
                        }
                    }
                    if (i < n && s.charAt(i) == '!') {
                        i++;
                        out.add(new Tok(TokKind.SHEET_PREFIX, sb.toString()));
                    } else {
                        out.add(new Tok(TokKind.IDENT, sb.toString()));
                    }
                    continue;
                }
                if (ch == '[') {
                    int start = i;
                    while (i < n && s.charAt(i) != '!') {
                        i++;
                    }
                    String ref = s.substring(start, i);
                    if (i < n && s.charAt(i) == '!') {
                        i++;
                    }
                    out.add(new Tok(TokKind.SHEET_PREFIX, ref));
                    continue;
                }
                if (ch == '#') {
                    int start = i++;
                    while (i < n && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '/' || s.charAt(i) == '!' || s.charAt(i) == '?')) {
                        char c = s.charAt(i++);
                        if (c == '!' || c == '?') {
                            break;
                        }
                    }
                    out.add(new Tok(TokKind.ERR, s.substring(start, i).toUpperCase(Locale.ROOT)));
                    continue;
                }
                if (Character.isDigit(ch) || (ch == '.' && i + 1 < n && Character.isDigit(s.charAt(i + 1)))) {
                    int start = i;
                    while (i < n && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                        i++;
                    }
                    if (i < n && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                        i++;
                        if (i < n && (s.charAt(i) == '+' || s.charAt(i) == '-')) {
                            i++;
                        }
                        while (i < n && Character.isDigit(s.charAt(i))) {
                            i++;
                        }
                    }
                    out.add(new Tok(TokKind.NUM, s.substring(start, i)));
                    continue;
                }
                if (Character.isLetter(ch) || ch == '_' || ch == '$') {
                    int start = i;
                    while (i < n && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_' || s.charAt(i) == '.' || s.charAt(i) == '$')) {
                        i++;
                    }
                    String word = s.substring(start, i);
                    if (i < n && s.charAt(i) == '!') {
                        i++;
                        out.add(new Tok(TokKind.SHEET_PREFIX, word));
                    } else if (word.equalsIgnoreCase("TRUE") || word.equalsIgnoreCase("FALSE")) {
                        out.add(new Tok(TokKind.BOOL, word));
                    } else if ((i >= n || s.charAt(i) != '(') && XlsxFormatUtil.parseCellRef(word) != null) {
                        out.add(new Tok(TokKind.CELL_REF, word));
                    } else {
                        out.add(new Tok(TokKind.IDENT, word));
                    }
                    continue;
                }
                if (ch == '<' && i + 1 < n && s.charAt(i + 1) == '>') {
                    out.add(new Tok(TokKind.NE, "<>"));
                    i += 2;
                    continue;
                }
                if (ch == '<' && i + 1 < n && s.charAt(i + 1) == '=') {
                    out.add(new Tok(TokKind.LE, "<="));
                    i += 2;
                    continue;
                }
                if (ch == '>' && i + 1 < n && s.charAt(i + 1) == '=') {
                    out.add(new Tok(TokKind.GE, ">="));
                    i += 2;
                    continue;
                }
                i++;
                switch (ch) {
                    case '(' -> out.add(new Tok(TokKind.LPAREN, "("));
                    case ')' -> out.add(new Tok(TokKind.RPAREN, ")"));
                    case ',' -> out.add(new Tok(TokKind.COMMA, ","));
                    case ':' -> out.add(new Tok(TokKind.COLON, ":"));
                    case '+' -> out.add(new Tok(TokKind.PLUS, "+"));
                    case '-' -> out.add(new Tok(TokKind.MINUS, "-"));
                    case '*' -> out.add(new Tok(TokKind.STAR, "*"));
                    case '/' -> out.add(new Tok(TokKind.SLASH, "/"));
                    case '^' -> out.add(new Tok(TokKind.CARET, "^"));
                    case '%' -> out.add(new Tok(TokKind.PERCENT, "%"));
                    case '&' -> out.add(new Tok(TokKind.AMP, "&"));
                    case '=' -> out.add(new Tok(TokKind.EQ, "="));
                    case '<' -> out.add(new Tok(TokKind.LT, "<"));
                    case '>' -> out.add(new Tok(TokKind.GT, ">"));
                    default -> {
                        // ignore unrecognized character
                    }
                }
            }
            out.add(new Tok(TokKind.EOF, ""));
            return out;
        }
    }
}
