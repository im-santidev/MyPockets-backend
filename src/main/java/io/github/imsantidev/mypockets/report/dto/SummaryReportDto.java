package io.github.imsantidev.mypockets.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.report.model.CashFlow;
import io.github.imsantidev.mypockets.report.model.Percentage;
import io.github.imsantidev.mypockets.report.model.SummaryReport;
import io.github.imsantidev.mypockets.report.model.SummaryReport.CurrencySummary;

/**
 * State of the money at the end of a period, compared with the previous period.
 */
public record SummaryReportDto(
        LocalDate from,
        LocalDate to,
        LocalDate previousFrom,
        LocalDate previousTo,
        List<CurrencySummaryDto> currencies) {

    /**
     * Percentages are {@code null} when there is nothing to compare with.
     */
    public record CurrencySummaryDto(
            AccountCurrency currency,
            BigDecimal available,
            BigDecimal debt,
            BigDecimal netWorth,
            BigDecimal monthsCovered,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal savings,
            BigDecimal savingsRate,
            BigDecimal previousIncome,
            BigDecimal previousExpense,
            BigDecimal previousSavings,
            BigDecimal incomeChange,
            BigDecimal expenseChange) {

        private static CurrencySummaryDto fromSummary(CurrencySummary summary) {
            CashFlow current = summary.cashFlow();
            CashFlow previous = summary.previousCashFlow();
            return new CurrencySummaryDto(
                    summary.currency(),
                    summary.available(),
                    summary.debt(),
                    summary.netWorth(),
                    summary.monthsCovered(),
                    current.income(),
                    current.expense(),
                    current.savings(),
                    current.savingsRate(),
                    previous.income(),
                    previous.expense(),
                    previous.savings(),
                    Percentage.change(previous.income(), current.income()),
                    Percentage.change(previous.expense(), current.expense()));
        }
    }

    public static SummaryReportDto fromReport(SummaryReport report) {
        return new SummaryReportDto(
                report.period().from(),
                report.period().to(),
                report.previousPeriod().from(),
                report.previousPeriod().to(),
                report.currencies().stream().map(CurrencySummaryDto::fromSummary).toList());
    }
}
