package io.github.imsantidev.mypockets.transaction.model;

import java.math.BigDecimal;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;

/**
 * Money of one currency in a month.
 *
 * @param expense expenses minus refunds, so it is negative when more money came back than was spent
 * @param netMovement change in the money of all the accounts, including transfers from or to another currency
 */
public record MonthlyTotal(
        AccountCurrency currency,
        Integer year,
        Integer month,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal netMovement) {
}
