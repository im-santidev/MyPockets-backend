package io.github.imsantidev.mypockets.report.dto;

import java.math.BigDecimal;
import java.util.List;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.report.model.CashFlow;
import io.github.imsantidev.mypockets.report.model.MonthlyReport;
import io.github.imsantidev.mypockets.report.model.MonthlyReport.CurrencyYear;
import io.github.imsantidev.mypockets.report.model.MonthlyReport.MonthSummary;

/**
 * Totals of a year and of each of its months.
 */
public record MonthlyReportDto(int year, List<CurrencyYearDto> currencies) {

    public record CurrencyYearDto(
            AccountCurrency currency,
            BigDecimal openingNetWorth,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal savings,
            BigDecimal savingsRate,
            List<MonthDto> months) {

        private static CurrencyYearDto fromYear(CurrencyYear year) {
            CashFlow cashFlow = year.cashFlow();
            return new CurrencyYearDto(
                    year.currency(),
                    year.openingNetWorth(),
                    cashFlow.income(),
                    cashFlow.expense(),
                    cashFlow.savings(),
                    cashFlow.savingsRate(),
                    year.months().stream().map(MonthDto::fromMonth).toList());
        }
    }

    /**
     * Month from 1 to 12. Its amounts are {@code null} if it is in the future, so charts do not draw it
     * as zero.
     */
    public record MonthDto(
            int month,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal savings,
            BigDecimal savingsRate,
            BigDecimal netWorth) {

        private static MonthDto fromMonth(MonthSummary summary) {
            CashFlow cashFlow = summary.cashFlow();
            if (cashFlow == null) {
                return new MonthDto(summary.month(), null, null, null, null, null);
            }
            return new MonthDto(
                    summary.month(),
                    cashFlow.income(),
                    cashFlow.expense(),
                    cashFlow.savings(),
                    cashFlow.savingsRate(),
                    summary.netWorth());
        }
    }

    public static MonthlyReportDto fromReport(MonthlyReport report) {
        return new MonthlyReportDto(
                report.year(),
                report.currencies().stream().map(CurrencyYearDto::fromYear).toList());
    }
}
