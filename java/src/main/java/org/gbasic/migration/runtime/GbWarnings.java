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
        var sites = RUN.get();
        if (!(sites == null ? PROCESS : sites).add(new Site(source, line, column))) return;
        String operation = switch (op) {
            case ADD -> "sum";
            case SUBTRACT -> "difference";
            case MULTIPLY -> "product";
        };
        String operands = left.kind() == GbNumber.Kind.INTEGER && right.kind() == GbNumber.Kind.INTEGER
                ? "integers" : "numbers";
        System.err.println("warning: this " + operation + " of two exact " + operands
                + " does not fit a whole number the runtime can hold, so the answer is approximate from here on at "
                + source + ":" + line + ":" + column + " [" + code + "]");
    }
}
