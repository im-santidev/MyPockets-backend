package io.github.imsantidev.mypockets.report.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.report.model.CategoryReport;
import io.github.imsantidev.mypockets.report.model.CategoryReport.CategoryTotal;
import io.github.imsantidev.mypockets.report.model.CategoryReport.CurrencyCategories;
import io.github.imsantidev.mypockets.report.model.CategoryReport.SubcategoryShare;
import io.github.imsantidev.mypockets.report.model.CategoryReportType;

/**
 * Money by category and subcategory. Every percentage is relative to the total of the currency.
 */
public record CategoryReportDto(
        LocalDate from,
        LocalDate to,
        CategoryReportType type,
        List<CurrencyCategoriesDto> currencies) {

    public record CurrencyCategoriesDto(
            AccountCurrency currency,
            BigDecimal total,
            List<CategoryTotalDto> categories) {

        private static CurrencyCategoriesDto fromCategories(CurrencyCategories categories) {
            return new CurrencyCategoriesDto(
                    categories.currency(),
                    categories.total(),
                    categories.categories().stream().map(CategoryTotalDto::fromTotal).toList());
        }
    }

    public record CategoryTotalDto(
            UUID oid,
            String name,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount,
            List<SubcategoryTotalDto> subcategories) {

        private static CategoryTotalDto fromTotal(CategoryTotal category) {
            return new CategoryTotalDto(
                    category.oid(),
                    category.name(),
                    category.total(),
                    category.percentage(),
                    category.transactionCount(),
                    category.subcategories().stream().map(SubcategoryTotalDto::fromShare).toList());
        }
    }

    public record SubcategoryTotalDto(
            UUID oid,
            String name,
            BigDecimal total,
            BigDecimal percentage,
            long transactionCount) {

        private static SubcategoryTotalDto fromShare(SubcategoryShare subcategory) {
            return new SubcategoryTotalDto(
                    subcategory.oid(),
                    subcategory.name(),
                    subcategory.total(),
                    subcategory.percentage(),
                    subcategory.transactionCount());
        }
    }

    public static CategoryReportDto fromReport(CategoryReport report) {
        return new CategoryReportDto(
                report.period().from(),
                report.period().to(),
                report.type(),
                report.currencies().stream().map(CurrencyCategoriesDto::fromCategories).toList());
    }
}
