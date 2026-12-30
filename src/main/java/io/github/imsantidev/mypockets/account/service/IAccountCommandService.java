package io.github.imsantidev.mypockets.account.service;

import java.math.BigDecimal;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.entity.AccountType;

public interface IAccountCommandService {

    AccountEntity create(UUID userOid, String name, AccountType type, AccountCurrency currency, BigDecimal initialBalance);
    AccountEntity update(UUID userOid, UUID accountOid, String name, BigDecimal initialBalance);
    AccountEntity changeStatus(UUID userOid, UUID accountOid, boolean active);
}
