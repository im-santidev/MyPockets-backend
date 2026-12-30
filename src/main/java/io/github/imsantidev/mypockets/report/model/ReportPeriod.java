package io.github.imsantidev.mypockets.report.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;

/**
 * Days that a report covers, both inclusive.
 */
public record ReportPeriod(LocalDate from, LocalDate to) {

    /**
     * Returns the period to compare this one with.
     * <ul>
     * <li>If it starts on the first day of a month, it moves back whole months and keeps the days:
     * December 1-15 is compared with November 1-15, and January 1 - June 10 with July 1 - December 10. A
     * complete month is always compared with a complete month, even if their lengths differ.</li>
     * <li>Otherwise, it is the same number of days just before this period.</li>
     * </ul>
     */
    public ReportPeriod previous() {
        if (from.getDayOfMonth() != 1) {
            long days = ChronoUnit.DAYS.between(from, to) + 1;
            return new ReportPeriod(from.minusDays(days), from.minusDays(1));
        }
        YearMonth lastMonth = YearMonth.from(to);
        long months = ChronoUnit.MONTHS.between(YearMonth.from(from), lastMonth) + 1;
        LocalDate previousTo = isEndOfMonth(to)
                ? lastMonth.minusMonths(months).atEndOfMonth()
                : to.minusMonths(months);
        return new ReportPeriod(from.minusMonths(months), previousTo);
    }

    /**
     * Returns the last month that is already complete at the end of the period.
     */
    public YearMonth lastCompleteMonth() {
        YearMonth month = YearMonth.from(to);
        return isEndOfMonth(to) ? month : month.minusMonths(1);
    }

    private static boolean isEndOfMonth(LocalDate date) {
        return date.getDayOfMonth() == date.lengthOfMonth();
    }
}
