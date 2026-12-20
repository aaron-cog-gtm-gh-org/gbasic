package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

@ResourceLock("java.lang.System.out")
@ResourceLock("java.lang.System.err")
class StatsNativeParityTest {
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root"));
    private static final Path NATIVE_FIXTURES = ROOT.resolve("java/src/test/resources");

    @TestFactory
    Stream<DynamicTest> existingNativeGoldens() {
        return Stream.of(
                new Driver("arima_mle", StatsNativeDrivers::stats_arima_mle_test),
                new Driver("arima", StatsNativeDrivers::stats_arima_test),
                new Driver("cluster", StatsNativeDrivers::stats_cluster_test),
                new Driver("correlation", StatsNativeDrivers::stats_correlation_test),
                new Driver("econ", StatsNativeDrivers::stats_econ_test),
                new Driver("expdesign", StatsNativeDrivers::stats_expdesign_test),
                new Driver("garch", StatsNativeDrivers::stats_garch_test),
                new Driver("glm_factors", StatsNativeDrivers::stats_glm_factors_test),
                new Driver("glm", StatsNativeDrivers::stats_glm_test),
                new Driver("inference", StatsNativeDrivers::stats_inference_test),
                new Driver("mediation", StatsNativeDrivers::stats_mediation_test),
                new Driver("ols", StatsNativeDrivers::stats_ols_test),
                new Driver("optimize", StatsNativeDrivers::stats_optimize_test),
                new Driver("power", StatsNativeDrivers::stats_power_test),
                new Driver("proportions", StatsNativeDrivers::stats_proportions_test),
                new Driver("reliability", StatsNativeDrivers::stats_reliability_test),
                new Driver("resample", StatsNativeDrivers::stats_resample_test),
                new Driver("robust_se", StatsNativeDrivers::stats_robust_se_test),
                new Driver("timeseries", StatsNativeDrivers::stats_timeseries_test))
                .map(d -> golden("examples/stats_" + d.name + "_test.bas", d));
    }

    @TestFactory
    Stream<DynamicTest> existingNativeSuites() {
        return Stream.of(
                new Driver("survival", StatsNativeDrivers::survival_test),
                new Driver("factor_analysis", StatsNativeDrivers::factor_analysis_test),
                new Driver("causal", StatsNativeDrivers::causal_test),
                new Driver("meta_analysis", StatsNativeDrivers::meta_analysis_test),
                new Driver("event_study", StatsNativeDrivers::event_study_test))
                .map(d -> golden("tests/" + d.name + "_test.bas", d));
    }

    private static DynamicTest golden(String source, Driver driver) {
        return dynamicTest(driver.name, () -> GoldenTestSupport.assertStdout(source, args -> {
            Result result = capture(driver.body);
            assertEquals(0, result.status, result.stderr);
            assertEquals("", result.stderr);
        }));
    }

    @TestFactory
    Stream<DynamicTest> nativeBranchAndDiagnosticSnapshots() {
        return Stream.of(
                new Driver("branches", StatsNativeDrivers::stats_native_branches),
                new Driver("warning", StatsNativeDrivers::stats_native_warning),
                new Driver("error", StatsNativeDrivers::stats_native_error),
                new Driver("matrix_error", StatsNativeDrivers::stats_native_matrix_error),
                new Driver("exact_boundaries", StatsNativeDrivers::stats_native_exact_boundaries))
                .map(d -> dynamicTest(d.name, () -> assertNative(d)));
    }

    private static void assertNative(Driver driver) throws IOException {
        String name = "stats_native_" + driver.name;
        int expectedStatus = Integer.parseInt(Files.readString(NATIVE_FIXTURES.resolve(name + ".status")).strip());
        String expectedStderr = Files.readString(NATIVE_FIXTURES.resolve(name + ".stderr"));
        String expectedStdout = Files.readString(NATIVE_FIXTURES.resolve(name + ".stdout"));
        var stdout = new ByteArrayOutputStream();
        PrintStream previous = System.out;
        Result actual;
        try (var output = new PrintStream(stdout, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            actual = capture(driver.body, ROOT.relativize(NATIVE_FIXTURES.resolve(name + ".bas")) + ":3:1");
        } finally {
            System.setOut(previous);
        }
        assertEquals(expectedStatus, actual.status, actual.stderr);
        assertEquals(expectedStderr, actual.stderr);
        assertEquals(expectedStdout, stdout.toString(StandardCharsets.UTF_8));
    }

    private static Result capture(Runnable body) {
        return capture(body, null);
    }

    private static Result capture(Runnable body, String callSite) {
        var stderr = new ByteArrayOutputStream();
        int status = 0;
        PrintStream previous = System.err;
        try (var error = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(error);
            try {
                body.run();
            } catch (GbError e) {
                status = 1;
                error.printf("runtime error at %s:%d:%d: %s%n", e.source(), e.line(), e.column(), e.getMessage());
                if (callSite != null && e.source().equals("stdlib/matrix.bas")) {
                    error.printf("  in library stats%n  in (top level)  %s%n", callSite);
                }
            }
        } finally {
            System.setErr(previous);
        }
        return new Result(status, stderr.toString(StandardCharsets.UTF_8));
    }

    private record Driver(String name, Runnable body) {}
    private record Result(int status, String stderr) {}
}
