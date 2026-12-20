package org.gbasic.migration.examples.datetime_cookbook;

import java.io.IOException;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

class DatetimeCookbookGoldenTest {
    @Test
    void datesAndDurationsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/01_dates_and_durations.bas",
                Example01DatesAndDurations::main);
    }

    @Test
    void componentsMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/02_components.bas", Example02Components::main);
    }

    @Test
    void durationAlgebraMatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/datetime_cookbook/03_duration_algebra.bas",
                Example03DurationAlgebra::main);
    }
}
