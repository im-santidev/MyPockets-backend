package io.github.imsantidev.mypockets.report.model;

import java.math.BigDecimal;
import java.util.List;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;

/**
 * Evolution of the money during a year.
 */
public record MonthlyReport(int year, List<CurrencyYear> currencies) {

    /**
     * @param openingNetWorth net worth at the end of the previous year
     * @param months always the twelve months
     */
    public record CurrencyYear(
            AccountCurrency currency,
            BigDecimal openingNetWorth,
            CashFlow cashFlow,
            List<MonthSummary> months) {
    }

    /**
     * @param cashFlow {@code null} in a future month
     * @param netWorth net worth at the end of the month, or today in the current one; {@code null} in a
     *        future month
     */
    public record MonthSummary(int month, CashFlow cashFlow, BigDecimal netWorth) {
    }
}
