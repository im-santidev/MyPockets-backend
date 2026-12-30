package io.github.imsantidev.mypockets.transaction.model;

import java.math.BigDecimal;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;

/**
 * Money in an account at the end of a day.
 */
public record AccountBalance(AccountEntity account, BigDecimal balance) {
}
