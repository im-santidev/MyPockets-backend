package io.github.imsantidev.mypockets.report.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountType;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.report.model.CashFlow;
import io.github.imsantidev.mypockets.report.model.CategoryReport;
import io.github.imsantidev.mypockets.report.model.CategoryReport.CategoryTotal;
import io.github.imsantidev.mypockets.report.model.CategoryReport.CurrencyCategories;
import io.github.imsantidev.mypockets.report.model.CategoryReport.SubcategoryShare;
import io.github.imsantidev.mypockets.report.model.CategoryReportType;
import io.github.imsantidev.mypockets.report.model.MonthlyReport;
import io.github.imsantidev.mypockets.report.model.MonthlyReport.CurrencyYear;
import io.github.imsantidev.mypockets.report.model.MonthlyReport.MonthSummary;
import io.github.imsantidev.mypockets.report.model.Percentage;
import io.github.imsantidev.mypockets.report.model.ReportPeriod;
import io.github.imsantidev.mypockets.report.model.SummaryReport;
import io.github.imsantidev.mypockets.report.model.SummaryReport.CurrencySummary;
import io.github.imsantidev.mypockets.report.service.IReportQueryService;
import io.github.imsantidev.mypockets.transaction.model.AccountBalance;
import io.github.imsantidev.mypockets.transaction.model.MonthlyTotal;
import io.github.imsantidev.mypockets.transaction.model.SubcategoryTotal;
import io.github.imsantidev.mypockets.transaction.service.ITransactionQueryService;
import lombok.RequiredArgsConstructor;

/**
 * Builds the reports from the totals of the transactions. Archived accounts count, because archiving an
 * account does not make its money or its past transactions disappear.
 */
@Service
@RequiredArgsConstructor
public class ReportQueryService implements IReportQueryService {

    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);

    /**
     * Complete months used to know how much the user usually spends.
     */
    private static final int COVERAGE_MONTHS = 3;

    private final ITransactionQueryService transactionQueryService;

    @Transactional(readOnly = true)
    @Override
    public SummaryReport getSummary(UUID userOid, LocalDate from, LocalDate to, ZoneId userZone) {
        ReportPeriod period = resolvePeriod(from, to, userZone);
        ReportPeriod previousPeriod = period.previous();
        Map<AccountCurrency, List<AccountBalance>> balances = getBalancesByCurrency(userOid, period.to(), userZone);
        Map<AccountCurrency, CashFlow> cashFlows = getCashFlows(userOid, period);
        Map<AccountCurrency, CashFlow> previousCashFlows = getCashFlows(userOid, previousPeriod);
        Map<AccountCurrency, BigDecimal> usualExpenses = getUsualExpenses(userOid, period.lastCompleteMonth());

        List<CurrencySummary> currencies = new ArrayList<>();
        balances.forEach((currency, accounts) -> {
            BigDecimal netWorth = sumBalances(accounts);
            BigDecimal debt = sumDebt(accounts);
            BigDecimal available = netWorth.add(debt);
            currencies.add(new CurrencySummary(
                    currency,
                    available,
                    debt,
                    monthsCovered(available, usualExpenses.get(currency)),
                    cashFlows.getOrDefault(currency, CashFlow.ZERO),
                    previousCashFlows.getOrDefault(currency, CashFlow.ZERO)));
        });
        return new SummaryReport(period, previousPeriod, currencies);
    }

    @Transactional(readOnly = true)
    @Override
    public CategoryReport getByCategory(UUID userOid, LocalDate from, LocalDate to, CategoryReportType type,
            ZoneId userZone) {
        ReportPeriod period = resolvePeriod(from, to, userZone);
        Map<AccountCurrency, List<SubcategoryTotal>> totals = transactionQueryService
                .getSubcategoryTotals(userOid, period.from(), period.to(), type.getTransactionTypes()).stream()
                .collect(Collectors.groupingBy(SubcategoryTotal::currency, TreeMap::new, Collectors.toList()));

        List<CurrencyCategories> currencies = totals.entrySet().stream()
                .map(entry -> toCurrencyCategories(entry.getKey(), entry.getValue()))
                .toList();
        return new CategoryReport(period, type, currencies);
    }

    /**
     * Shows the twelve months of a year.
     *
     * @param year year of the report, or {@code null} for the current one
     */
    @Transactional(readOnly = true)
    @Override
    public MonthlyReport getByMonth(UUID userOid, Integer year, ZoneId userZone) {
        LocalDate today = LocalDate.now(userZone);
        int reportYear = year != null ? year : today.getYear();
        if (reportYear > today.getYear() || reportYear < MIN_DATE.getYear()) {
            throw new MPException("error.report.invalidYear", HttpStatus.BAD_REQUEST);
        }

        LocalDate firstDay = LocalDate.of(reportYear, 1, 1);
        LocalDate lastDay = LocalDate.of(reportYear, 12, 31);
        int lastMonth = reportYear == today.getYear() ? today.getMonthValue() : 12;
        Map<AccountCurrency, List<MonthlyTotal>> totals = transactionQueryService
                .getMonthlyTotals(userOid, firstDay, lastDay.isAfter(today) ? today : lastDay).stream()
                .collect(Collectors.groupingBy(MonthlyTotal::currency));

        List<CurrencyYear> currencies = getBalancesByCurrency(userOid, firstDay.minusDays(1), userZone)
                .entrySet().stream()
                .map(entry -> toCurrencyYear(entry.getKey(), sumBalances(entry.getValue()),
                        totals.getOrDefault(entry.getKey(), List.of()), lastMonth))
                .toList();
        return new MonthlyReport(reportYear, currencies);
    }

    /**
     * Completes the missing dates: the end is today and the start is the first day of the month of the
     * end. A future end becomes today, so an unfinished month is compared with the same days of the
     * previous one.
     */
    private static ReportPeriod resolvePeriod(LocalDate from, LocalDate to, ZoneId userZone) {
        LocalDate today = LocalDate.now(userZone);
        LocalDate end = to == null || to.isAfter(today) ? today : to;
        LocalDate start = from != null ? from : end.withDayOfMonth(1);
        if (start.isAfter(end) || start.isBefore(MIN_DATE)) {
            throw new MPException("error.report.invalidPeriod", HttpStatus.BAD_REQUEST);
        }
        return new ReportPeriod(start, end);
    }

    /**
     * Groups the balances of all the accounts, so the result has every currency that the user uses.
     */
    private Map<AccountCurrency, List<AccountBalance>> getBalancesByCurrency(UUID userOid, LocalDate date,
            ZoneId userZone) {
        return transactionQueryService.getBalances(userOid, date, userZone).stream()
                .collect(Collectors.groupingBy(balance -> balance.account().getCurrency(), TreeMap::new,
                        Collectors.toList()));
    }

    private Map<AccountCurrency, CashFlow> getCashFlows(UUID userOid, ReportPeriod period) {
        return transactionQueryService.getMonthlyTotals(userOid, period.from(), period.to()).stream()
                .collect(Collectors.toMap(MonthlyTotal::currency, ReportQueryService::toCashFlow, CashFlow::plus));
    }

    /**
     * Calculates the average expense of the last complete months. Months without expenses are ignored,
     * so a user who has just started does not get an average that is too low.
     */
    private Map<AccountCurrency, BigDecimal> getUsualExpenses(UUID userOid, YearMonth lastMonth) {
        LocalDate from = lastMonth.minusMonths(COVERAGE_MONTHS - 1L).atDay(1);
        return transactionQueryService.getMonthlyTotals(userOid, from, lastMonth.atEndOfMonth()).stream()
                .filter(total -> total.expense().signum() > 0)
                .collect(Collectors.groupingBy(MonthlyTotal::currency,
                        Collectors.collectingAndThen(Collectors.toList(), ReportQueryService::averageExpense)));
    }

    private static BigDecimal averageExpense(List<MonthlyTotal> totals) {
        return sum(totals, MonthlyTotal::expense)
                .divide(BigDecimal.valueOf(totals.size()), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal monthsCovered(BigDecimal available, BigDecimal usualExpense) {
        if (usualExpense == null) {
            return null;
        }
        return available.max(BigDecimal.ZERO).divide(usualExpense, 1, RoundingMode.HALF_UP);
    }

    private static BigDecimal sumBalances(List<AccountBalance> balances) {
        return sum(balances, AccountBalance::balance);
    }

    /**
     * Adds up what is pending on the credit cards. Only they count as debt: an overdrawn bank account
     * reduces the available money instead.
     */
    private static BigDecimal sumDebt(List<AccountBalance> balances) {
        List<AccountBalance> debts = balances.stream()
                .filter(balance -> balance.account().getType() == AccountType.CREDIT_CARD
                        && balance.balance().signum() < 0)
                .toList();
        return sumBalances(debts).negate();
    }

    private static CurrencyCategories toCurrencyCategories(AccountCurrency currency, List<SubcategoryTotal> totals) {
        BigDecimal currencyTotal = sum(totals, SubcategoryTotal::total);
        List<CategoryTotal> categories = totals.stream()
                .collect(Collectors.groupingBy(SubcategoryTotal::categoryOid))
                .values().stream()
                .map(subcategories -> toCategoryTotal(subcategories, currencyTotal))
                .sorted(Comparator.comparing(CategoryTotal::total).reversed().thenComparing(CategoryTotal::name))
                .toList();
        return new CurrencyCategories(currency, currencyTotal, categories);
    }

    private static CategoryTotal toCategoryTotal(List<SubcategoryTotal> totals, BigDecimal currencyTotal) {
        BigDecimal categoryTotal = sum(totals, SubcategoryTotal::total);
        List<SubcategoryShare> subcategories = totals.stream()
                .map(total -> new SubcategoryShare(
                        total.subcategoryOid(),
                        total.subcategoryName(),
                        total.total(),
                        Percentage.of(total.total(), currencyTotal),
                        total.transactionCount()))
                .sorted(Comparator.comparing(SubcategoryShare::total).reversed()
                        .thenComparing(SubcategoryShare::name))
                .toList();
        return new CategoryTotal(
                totals.getFirst().categoryOid(),
                totals.getFirst().categoryName(),
                categoryTotal,
                Percentage.of(categoryTotal, currencyTotal),
                totals.stream().mapToLong(SubcategoryTotal::transactionCount).sum(),
                subcategories);
    }

    /**
     * Builds the twelve months, carrying the net worth from each month to the next.
     *
     * @param lastMonth last month with data; the following ones are in the future
     */
    private static CurrencyYear toCurrencyYear(AccountCurrency currency, BigDecimal openingNetWorth,
            List<MonthlyTotal> totals, int lastMonth) {
        Map<Integer, MonthlyTotal> totalsByMonth = totals.stream()
                .collect(Collectors.toMap(MonthlyTotal::month, Function.identity()));
        List<MonthSummary> months = new ArrayList<>();
        CashFlow yearCashFlow = CashFlow.ZERO;
        BigDecimal netWorth = openingNetWorth;
        for (int month = 1; month <= 12; month++) {
            if (month > lastMonth) {
                months.add(new MonthSummary(month, null, null));
                continue;
            }
            MonthlyTotal total = totalsByMonth.get(month);
            CashFlow cashFlow = total != null ? toCashFlow(total) : CashFlow.ZERO;
            netWorth = total != null ? netWorth.add(total.netMovement()) : netWorth;
            yearCashFlow = yearCashFlow.plus(cashFlow);
            months.add(new MonthSummary(month, cashFlow, netWorth));
        }
        return new CurrencyYear(currency, openingNetWorth, yearCashFlow, months);
    }

    private static CashFlow toCashFlow(MonthlyTotal total) {
        return new CashFlow(total.income(), total.expense());
    }

    private static <T> BigDecimal sum(Collection<T> items, Function<T, BigDecimal> value) {
        return items.stream().map(value).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
    }
}
