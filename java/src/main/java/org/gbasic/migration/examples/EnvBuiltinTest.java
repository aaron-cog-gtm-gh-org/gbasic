package org.gbasic.migration.examples;

import java.util.function.Function;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

public final class EnvBuiltinTest {
    private EnvBuiltinTest() {}

    public static void main(String[] args) {
        run(System::getenv);
    }

    static void run(Function<String, String> environment) {
        GbPrint.print(env(environment, "GBASIC_ENV_TEST_VALUE"));
        GbPrint.print(env(environment, "GBASIC_ENV_TEST_MISSING") == Missing.UNKNOWN);
    }

    private static Object env(Function<String, String> environment, String name) {
        String value = environment.apply(name);
        return value == null ? Missing.UNKNOWN : value;
    }
}
