package io.github.imsantidev.mypockets.report.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;

/**
 * Money by category, from the highest total to the lowest. Every percentage is relative to the total of
 * the currency, and is {@code null} if that total is not positive.
 */
public record CategoryReport(ReportPeriod period, CategoryReportType type, List<CurrencyCategories> currencies) {

    public record CurrencyCategories(AccountCurrency currency, BigDecimal total, List<CategoryTotal> categories) {
    }

    public record CategoryTotal(
            UUID oid,
            String name,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount,
            List<SubcategoryShare> subcategories) {
    }

    public record SubcategoryShare(
            UUID oid,
            String name,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount) {
    }
}
