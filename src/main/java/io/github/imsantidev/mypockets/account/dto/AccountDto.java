package io.github.imsantidev.mypockets.account.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.entity.AccountType;

public record AccountDto(
        UUID oid,
        String name,
        AccountType type,
        AccountCurrency currency,
        BigDecimal initialBalance,
        boolean active,
        Instant createdAt) {

    public static AccountDto fromEntity(AccountEntity account) {
        return new AccountDto(
                account.getOid(),
                account.getName(),
                account.getType(),
                account.getCurrency(),
                account.getInitialBalance(),
                account.isActive(),
                account.getCreatedAt());
    }
}
