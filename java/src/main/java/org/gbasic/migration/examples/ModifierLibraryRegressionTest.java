package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;

public final class ModifierLibraryRegressionTest {
    private ModifierLibraryRegressionTest() {}

    public static void main(String[] args) {
        run(System.out, System.err);
    }

    static void run(PrintStream out, PrintStream err) {
        var modifiers = new Assignments(err);
        modifiers.load("private_mods", "whisper", false, ModifierLibraryRegressionTest::lower);
        modifiers.load("exported_mods", "shout", true, ModifierLibraryRegressionTest::upper);
        modifiers.load("imported_base", "marker", true, ModifierLibraryRegressionTest::upper);
        modifiers.load("first_mods", "pick", true, ignored -> "first");
        modifiers.load("second_mods", "pick", true, ignored -> "second");

        try {
            modifiers.apply(null, "whisper", "HELLO", 53);
        } catch (MissingModifier ignored) {
            GbPrint.print(out, "private modifier unavailable");
        }

        GbPrint.print(out, modifiers.apply(null, "shout", "hello", 60));
        modifiers.local("marker", ModifierLibraryRegressionTest::lower, 63);
        GbPrint.print(out, modifiers.apply(null, "marker", "LOCAL", 67));
        GbPrint.print(out, modifiers.apply(null, "pick", "ignored", 70));

        String name = "Joe";
        if (matches("text", name, "joe")) {
            GbPrint.print(out, "qualified text match");
        }
        if (matches("stricttext", name, "joe")) {
            GbPrint.print(out, "qualified strict match");
        }
    }

    static boolean matches(String library, String left, String right) {
        return switch (library) {
            case "text" -> lower(left).equals(lower(right));
            case "stricttext" -> left.equals(right);
            default -> throw new MissingModifier(library + ".caseless");
        };
    }

    private static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private static String upper(String value) {
        return value.toUpperCase(Locale.ROOT);
    }

    static final class MissingModifier extends RuntimeException {
        MissingModifier(String name) {
            super("assign modifier not found: " + name);
        }
    }

    static final class Assignments {
        private record Definition(String library, String name, UnaryOperator<String> body) {}

        private final List<Definition> definitions = new ArrayList<>();
        private final List<Definition> warned = new ArrayList<>();
        private final PrintStream err;

        Assignments(PrintStream err) {
            this.err = err;
        }

        void load(String library, String name, boolean exported, UnaryOperator<String> body) {
            int index = lastDefinition(name);
            if (exported && (index < 0 || definitions.get(index).library != null)) {
                definitions.add(new Definition(library, name, body));
            }
        }

        void local(String name, UnaryOperator<String> body, int line) {
            Definition local = new Definition(null, name, body);
            int index = lastDefinition(name);
            if (index < 0) {
                definitions.add(local);
                return;
            }
            Definition previous = definitions.set(index, local);
            if (previous.library != null) {
                warn("local modifier '" + name + "' overrides modifier from library '" + previous.library + "'", line);
            }
        }

        private int lastDefinition(String name) {
            for (int i = definitions.size() - 1; i >= 0; i--) {
                if (definitions.get(i).name.equals(name)) {
                    return i;
                }
            }
            return -1;
        }

        String apply(String library, String name, String value, int line) {
            for (int i = definitions.size() - 1; i >= 0; i--) {
                Definition def = definitions.get(i);
                if (def.name.equals(name) && (library == null || library.equals(def.library))) {
                    if (library == null && def.library != null && !warned.contains(def)) {
                        warnOverride(def, i, line);
                    }
                    return def.body.apply(value);
                }
            }
            throw new MissingModifier(name);
        }

        private void warnOverride(Definition winner, int index, int line) {
            for (int i = index - 1; i >= 0; i--) {
                Definition other = definitions.get(i);
                if (other.library != null && !other.library.equals(winner.library) && other.name.equals(winner.name)) {
                    warn("modifier '" + winner.name + "' from library '" + winner.library
                            + "' overrides modifier from library '" + other.library + "'", line);
                    warned.add(winner);
                    return;
                }
            }
        }

        private void warn(String message, int line) {
            GbPrint.print(err, "warning: " + message + " at examples/modifier_library_regression_test.bas:"
                    + line + ":5 [2102]");
        }
    }
}
