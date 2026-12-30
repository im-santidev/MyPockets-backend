package io.github.imsantidev.mypockets.transaction.dto;

import java.math.BigDecimal;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.entity.AccountType;
import io.github.imsantidev.mypockets.transaction.model.AccountBalance;

public record AccountBalanceDto(
        UUID accountOid,
        String accountName,
        AccountType type,
        AccountCurrency currency,
        boolean active,
        BigDecimal balance) {

    public static AccountBalanceDto fromBalance(AccountBalance accountBalance) {
        AccountEntity account = accountBalance.account();
        return new AccountBalanceDto(
                account.getOid(),
                account.getName(),
                account.getType(),
                account.getCurrency(),
                account.isActive(),
                accountBalance.balance());
    }
}
