package io.github.imsantidev.mypockets.report.model;

import java.math.BigDecimal;

/**
 * Money earned and spent. Transfers are neither, and refunds are already subtracted from the expense.
 */
public record CashFlow(BigDecimal income, BigDecimal expense) {

    public static final CashFlow ZERO = new CashFlow(BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2));

    public CashFlow plus(CashFlow other) {
        return new CashFlow(income.add(other.income), expense.add(other.expense));
    }

    /**
     * Returns the income that was not spent. It is negative if the user spent more than they earned.
     */
    public BigDecimal savings() {
        return income.subtract(expense);
    }

    /**
     * Returns the percentage of the income that was saved, or {@code null} without income.
     */
    public BigDecimal savingsRate() {
        return Percentage.of(savings(), income);
    }
}
