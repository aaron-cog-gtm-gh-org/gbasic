package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Cell coordinates and recalculation dependencies for the cookbook workbook.
 */
final class XlsxCookbookFormula {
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

    static XlsxFormulaEngine.EvalOutcome evaluate(String formula, String sheet,
            BiFunction<String, String, XlsxFormulaEngine.Val> cellLookup) {
        return XlsxFormulaEngine.evaluate(formula, sheet, new XlsxFormulaEngine.SheetLookup() {
            @Override public XlsxFormulaEngine.Val cellValue(String name, int row, int col) {
                return cellLookup.apply(name, formatCellRef(col, row));
            }
            @Override public int lastRow(String name) {
                return 0;
            }
            @Override public boolean hasSheet(String name) {
                return true;
            }
        });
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
}
