package io.github.imsantidev.mypockets.report.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReportPeriodTest {

    @ParameterizedTest(name = "{0}..{1} -> {2}..{3}")
    @DisplayName("previous() moves whole months back from day 1, or the same number of days otherwise")
    @CsvSource({
            // Unfinished month against the same days of the previous one
            "2026-12-01, 2026-12-15, 2026-11-01, 2026-11-15",
            "2026-12-01, 2026-12-30, 2026-11-01, 2026-11-30",
            "2026-12-01, 2026-12-01, 2026-11-01, 2026-11-01",
            // The previous month is shorter
            "2026-03-01, 2026-03-30, 2026-02-01, 2026-02-28",
            "2024-03-01, 2024-03-29, 2024-02-01, 2024-02-29",
            // Complete months
            "2026-03-01, 2026-03-31, 2026-02-01, 2026-02-28",
            "2024-03-01, 2024-03-31, 2024-02-01, 2024-02-29",
            "2026-02-01, 2026-02-28, 2026-01-01, 2026-01-31",
            "2024-02-01, 2024-02-29, 2024-01-01, 2024-01-31",
            "2024-02-01, 2024-02-28, 2024-01-01, 2024-01-28",
            "2026-04-01, 2026-04-30, 2026-03-01, 2026-03-31",
            // Across years
            "2026-01-01, 2026-01-31, 2025-12-01, 2025-12-31",
            "2026-01-01, 2026-12-31, 2025-01-01, 2025-12-31",
            "2024-01-01, 2024-12-31, 2023-01-01, 2023-12-31",
            "2026-01-01, 2026-06-10, 2025-07-01, 2025-12-10",
            "2026-01-01, 2026-02-28, 2025-11-01, 2025-12-31",
            // Not starting on day 1
            "2026-12-10, 2026-12-10, 2026-12-09, 2026-12-09",
            "2026-12-10, 2026-12-19, 2026-11-30, 2026-12-09",
            "2024-02-29, 2024-03-01, 2024-02-27, 2024-02-28",
            "2026-01-02, 2026-01-31, 2025-12-03, 2026-01-01"
    })
    void previousPeriod(LocalDate from, LocalDate to, LocalDate previousFrom, LocalDate previousTo) {
        assertThat(new ReportPeriod(from, to).previous()).isEqualTo(new ReportPeriod(previousFrom, previousTo));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({ "2026-12-30, 2026-11", "2026-12-31, 2026-12", "2024-02-28, 2024-01", "2024-02-29, 2024-02",
            "2025-02-28, 2025-02", "2026-01-15, 2025-12" })
    void lastCompleteMonth(LocalDate to, YearMonth expected) {
        assertThat(new ReportPeriod(LocalDate.of(2020, 1, 1), to).lastCompleteMonth()).isEqualTo(expected);
    }
}
