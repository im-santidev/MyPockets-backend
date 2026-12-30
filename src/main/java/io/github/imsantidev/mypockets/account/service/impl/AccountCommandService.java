package io.github.imsantidev.mypockets.account.service.impl;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.entity.AccountType;
import io.github.imsantidev.mypockets.account.repository.AccountRepository;
import io.github.imsantidev.mypockets.account.service.IAccountCommandService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import lombok.RequiredArgsConstructor;

/**
 * Changes the accounts of a user. Names are unique per user ignoring case, including archived
 * accounts, so restoring an account never creates a duplicate. The database only rejects identical names,
 * so the user is locked before checking one: otherwise two simultaneous requests could save "Nequi" and
 * "NEQUI".
 */
@Service
@RequiredArgsConstructor
public class AccountCommandService implements IAccountCommandService {

    private final AccountRepository accountRepository;
    private final IUserCommandService userCommandService;

    @Transactional
    @Override
    public AccountEntity create(UUID userOid, String name, AccountType type, AccountCurrency currency,
            BigDecimal initialBalance) {
        validateBalance(type, initialBalance);
        UserEntity user = userCommandService.lock(userOid);
        if (accountRepository.existsByUserOidAndNameIgnoreCase(userOid, AccountEntity.normalizeName(name))) {
            throw nameExists();
        }

        AccountEntity account = AccountEntity.builder()
                .user(user)
                .name(name)
                .type(type)
                .currency(currency)
                .initialBalance(initialBalance)
                .build();
        return accountRepository.save(account);
    }

    @Transactional
    @Override
    public AccountEntity update(UUID userOid, UUID accountOid, String name, BigDecimal initialBalance) {
        userCommandService.lock(userOid);
        AccountEntity account = findAndLock(userOid, accountOid);
        validateBalance(account.getType(), initialBalance);
        if (accountRepository.existsByUserOidAndNameIgnoreCaseAndOidNot(
                userOid, AccountEntity.normalizeName(name), accountOid)) {
            throw nameExists();
        }

        account.setName(name);
        account.setInitialBalance(initialBalance);
        return account;
    }

    /**
     * Archives or restores an account. Archived accounts keep their data.
     */
    @Transactional
    @Override
    public AccountEntity changeStatus(UUID userOid, UUID accountOid, boolean active) {
        AccountEntity account = findAndLock(userOid, accountOid);
        account.setActive(active);
        return account;
    }

    /**
     * Loads the account inside the current transaction and locks it. Hibernate updates every column, so
     * without the lock two simultaneous changes could undo each other. It does not use the query service
     * because entities loaded in a read-only transaction would silently lose their changes.
     */
    private AccountEntity findAndLock(UUID userOid, UUID accountOid) {
        return accountRepository.findWithLockByOidAndUserOid(accountOid, userOid)
                .orElseThrow(() -> new MPException("error.account.notFound", HttpStatus.NOT_FOUND));
    }

    private static void validateBalance(AccountType type, BigDecimal initialBalance) {
        if (initialBalance.signum() < 0 && !type.allowsNegativeBalance()) {
            throw new MPException("error.account.negativeBalanceNotAllowed", HttpStatus.BAD_REQUEST);
        }
    }

    private static MPException nameExists() {
        return new MPException("error.account.nameExists", HttpStatus.CONFLICT);
    }
}
