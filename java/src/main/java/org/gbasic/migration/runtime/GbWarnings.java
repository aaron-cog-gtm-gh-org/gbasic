package org.gbasic.migration.runtime;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class GbWarnings {
    private record Site(String source, int line, int column) {}

    private static final Set<Site> PROCESS = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Set<Site>> RUN = new ThreadLocal<>();

    private GbWarnings() {}

    public static void inNewRun(Runnable action) {
        var previous = RUN.get();
        RUN.set(new HashSet<>());
        try {
            action.run();
        } finally {
            if (previous == null) RUN.remove();
            else RUN.set(previous);
        }
    }

    public static void exactnessOverflow(String source, int line, int column, int code,
                                         GbNumber.Operator op, GbNumber left, GbNumber right) {
        String operation = switch (op) {
            case ADD -> "sum";
            case SUBTRACT -> "difference";
            case MULTIPLY -> "product";
        };
        String operands = left.kind() == GbNumber.Kind.INTEGER && right.kind() == GbNumber.Kind.INTEGER
                ? "integers" : "numbers";
        exactnessOverflow(source, line, column, code, operation, operands);
    }

    public static void exactnessOverflow(String source, int line, int column, int code,
                                         String operation, String operands) {
        if (!firstAt(new Site(source, line, column))) return;
        System.err.println("warning: this " + operation + " of two exact " + operands
                + " does not fit a whole number the runtime can hold, so the answer is approximate from here on at "
                + source + ":" + line + ":" + column + " [" + code + "]");
    }

    public static void numericTextComparison(GbOps.Site site, Object left, Object right) {
        Object number = left instanceof String ? right : left;
        Object text = left instanceof String ? left : right;
        if (!(text instanceof String value) || !"number".equals(GbOps.type(number))) return;
        try {
            GbNumber.parse(value);
        } catch (NumberFormatException e) {
            return;
        }
        if (!firstAt(new Site(site.source(), site.line(), site.column()))) return;
        System.err.println("warning: the number " + GbPrint.format(number) + " and the text \""
                + value.substring(0, Math.min(40, value.length()))
                + "\" are not equal, since text is never a number; convert one side with number() or {number}"
                + " to compare them as numbers at " + site.source() + ":" + site.line() + ":" + site.column() + " [2122]");
    }

    private static boolean firstAt(Site site) {
        var sites = RUN.get();
        return (sites == null ? PROCESS : sites).add(site);
    }
}
