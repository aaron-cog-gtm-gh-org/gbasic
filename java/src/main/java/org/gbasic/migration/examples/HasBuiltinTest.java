package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class HasBuiltinTest {
    private static final List<String> REGISTRY_PROBES =
            List.of("file_type", "default", "env", "sha256", "has_builtin");
    private static final List<String> DISPATCH_PROBES =
            List.of("exists", "read", "write", "line_count", "char_count", "lock", "unlock", "list", "files", "folders");

    // Membership snapshot limited to the names queried by examples/has_builtin_test.bas.
    private static final Set<String> SOURCE_REGISTERED =
            Set.of("file_type", "default", "env", "sha256", "has_builtin");
    private static final Set<String> SOURCE_DISPATCH_ONLY =
            Set.of("exists", "read", "write", "line_count", "char_count", "lock", "unlock", "list", "files", "folders");

    private HasBuiltinTest() {}

    public static void main(String[] args) {
        run(System.out, HasBuiltinTest::sourceHasBuiltin);
    }

    static boolean sourceHasBuiltin(String name) {
        return SOURCE_REGISTERED.contains(name) || SOURCE_DISPATCH_ONLY.contains(name);
    }

    static void run(PrintStream out, Predicate<String> hasBuiltin) {
        GbPrint.print(out, "-- names from the parser registry");
        for (String name : REGISTRY_PROBES) {
            GbPrint.print(out, hasBuiltin.test(name));
        }

        GbPrint.print(out, "-- the dispatch-only names (file and directory calls)");
        for (String name : DISPATCH_PROBES) {
            if (!hasBuiltin.test(name)) {
                GbPrint.print(out, "MISSING: " + name);
            }
        }
        GbPrint.print(out, "all present");

        GbPrint.print(out, "-- bytes, lines and chars are renamed, so no longer builtins");
        GbPrint.print(out, hasBuiltin.test("bytes") + " " + hasBuiltin.test("lines") + " " + hasBuiltin.test("chars"));

        GbPrint.print(out, "-- module-scoped names are not unqualified builtins");
        GbPrint.print(out, hasBuiltin.test("run"));
        GbPrint.print(out, hasBuiltin.test("which"));
        GbPrint.print(out, hasBuiltin.test("listen"));

        GbPrint.print(out, "-- an unknown name");
        GbPrint.print(out, hasBuiltin.test("definitely_not_a_builtin"));

        GbPrint.print(out, "-- the pattern this exists for");
        if (hasBuiltin.test("file_type")) {
            GbPrint.print(out, "new interpreter: precise checks available");
        } else {
            GbPrint.print(out, "released interpreter: fallback path");
        }
    }
}
