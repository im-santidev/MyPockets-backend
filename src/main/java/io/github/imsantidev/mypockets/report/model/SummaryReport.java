package io.github.imsantidev.mypockets.report.model;

import java.math.BigDecimal;
import java.util.List;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;

/**
 * General state of the money, with one summary per currency because currencies are never converted.
 */
public record SummaryReport(ReportPeriod period, ReportPeriod previousPeriod, List<CurrencySummary> currencies) {

    /**
     * Balances at the end of the period and cash flow during it.
     *
     * @param available money in the accounts, including credit cards with a balance in favor
     * @param debt pending amount of the credit cards, as a positive number
     * @param monthsCovered months that the available money lasts at the recent rate of spending, or
     *        {@code null} if there are no recent expenses
     */
    public record CurrencySummary(
            AccountCurrency currency,
            BigDecimal available,
            BigDecimal debt,
            BigDecimal monthsCovered,
            CashFlow cashFlow,
            CashFlow previousCashFlow) {

        public BigDecimal netWorth() {
            return available.subtract(debt);
        }
    }
}
