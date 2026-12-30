package io.github.imsantidev.mypockets.transaction.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.account.service.IAccountQueryService;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.category.service.ICategoryQueryService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import io.github.imsantidev.mypockets.transaction.model.TransactionData;
import io.github.imsantidev.mypockets.transaction.repository.TransactionRepository;
import io.github.imsantidev.mypockets.transaction.service.ITransactionCommandService;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;
import lombok.RequiredArgsConstructor;

/**
 * Changes the transactions of a user. The balance is not checked: an account may go below zero when
 * the user has not registered an income yet.
 */
@Service
@RequiredArgsConstructor
public class TransactionCommandService implements ITransactionCommandService {

    /**
     * Oldest accepted date. It catches typing mistakes such as the year 26 instead of 2026.
     */
    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);

    private final TransactionRepository transactionRepository;
    private final IAccountQueryService accountQueryService;
    private final ICategoryQueryService categoryQueryService;
    private final IUserQueryService userQueryService;

    @Transactional
    @Override
    public TransactionEntity create(UUID userOid, TransactionData data, ZoneId userZone) {
        TransactionEntity transaction = new TransactionEntity(userQueryService.findByOid(userOid));
        applyData(userOid, transaction, data, userZone);
        return transactionRepository.save(transaction);
    }

    /**
     * Replaces all the data of a transaction. It may keep an account or subcategory archived after it
     * was created, but it cannot change to an archived one.
     */
    @Transactional
    @Override
    public TransactionEntity update(UUID userOid, UUID transactionOid, TransactionData data,
            ZoneId userZone) {
        TransactionEntity transaction = findAndLock(userOid, transactionOid);
        applyData(userOid, transaction, data, userZone);
        return transaction;
    }

    /**
     * Voids or restores a transaction. A voided transaction keeps its data.
     */
    @Transactional
    @Override
    public TransactionEntity changeStatus(UUID userOid, UUID transactionOid, boolean active) {
        TransactionEntity transaction = findAndLock(userOid, transactionOid);
        transaction.setActive(active);
        return transaction;
    }

    /**
     * Loads the transaction and locks it, so two simultaneous changes cannot undo each other. It does
     * not use the query service because entities loaded in a read-only transaction would silently lose
     * their changes.
     */
    private TransactionEntity findAndLock(UUID userOid, UUID transactionOid) {
        return transactionRepository.findWithLockByOidAndUserOid(transactionOid, userOid)
                .orElseThrow(() -> new MPException("error.transaction.notFound", HttpStatus.NOT_FOUND));
    }

    /**
     * Validates all the data before changing the transaction.
     */
    private void applyData(UUID userOid, TransactionEntity transaction, TransactionData data,
            ZoneId userZone) {
        validateTypeData(data);
        if (data.date().isAfter(LocalDate.now(userZone))) {
            throw badRequest("error.transaction.futureDate");
        }
        if (data.date().isBefore(MIN_DATE)) {
            throw badRequest("error.transaction.dateTooOld");
        }

        AccountEntity sourceAccount = findAccount(userOid, data.sourceAccountOid(), transaction);
        AccountEntity destinationAccount = findAccount(userOid, data.destinationAccountOid(), transaction);
        SubcategoryEntity subcategory = findSubcategory(userOid, data.subcategoryOid(), transaction);
        validateDestinationAmount(sourceAccount, destinationAccount, data);

        transaction.setType(data.type());
        transaction.setSourceAccount(sourceAccount);
        transaction.setDestinationAccount(destinationAccount);
        transaction.setSubcategory(subcategory);
        transaction.setAmount(data.amount());
        transaction.setDestinationAmount(data.destinationAmount());
        transaction.setDate(data.date());
        transaction.setDescription(data.description());
    }

    /**
     * Checks that the transaction has exactly the accounts and subcategory that its type needs.
     */
    private static void validateTypeData(TransactionData data) {
        TransactionType type = data.type();
        boolean validAccounts = type.hasSourceAccount() == (data.sourceAccountOid() != null)
                && type.hasDestinationAccount() == (data.destinationAccountOid() != null);
        if (!validAccounts) {
            throw badRequest(switch (type) {
                case INCOME -> "error.transaction.incomeAccounts";
                case EXPENSE -> "error.transaction.expenseAccounts";
                case TRANSFER -> "error.transaction.transferAccounts";
                case REFUND -> "error.transaction.refundAccounts";
            });
        }
        if (type == TransactionType.TRANSFER && data.sourceAccountOid().equals(data.destinationAccountOid())) {
            throw badRequest("error.transaction.sameAccount");
        }
        if (type.hasSubcategory() != (data.subcategoryOid() != null)) {
            throw badRequest(type.hasSubcategory()
                    ? "error.transaction.subcategoryRequired"
                    : "error.transaction.subcategoryNotAllowed");
        }
    }

    /**
     * Checks that the destination amount is present only in a transfer between different currencies.
     */
    private static void validateDestinationAmount(AccountEntity sourceAccount, AccountEntity destinationAccount,
            TransactionData data) {
        boolean differentCurrencies = sourceAccount != null && destinationAccount != null
                && sourceAccount.getCurrency() != destinationAccount.getCurrency();
        if (differentCurrencies != (data.destinationAmount() != null)) {
            throw badRequest(differentCurrencies
                    ? "error.transaction.destinationAmountRequired"
                    : "error.transaction.destinationAmountNotAllowed");
        }
    }

    /**
     * Finds an account that the transaction can use, or returns {@code null} if there is no {@code oid}.
     */
    private AccountEntity findAccount(UUID userOid, UUID accountOid, TransactionEntity transaction) {
        if (accountOid == null) {
            return null;
        }
        AccountEntity account = accountQueryService.findByOid(userOid, accountOid);
        boolean alreadyUsed = isAccount(transaction.getSourceAccount(), accountOid)
                || isAccount(transaction.getDestinationAccount(), accountOid);
        if (!account.isActive() && !alreadyUsed) {
            throw new MPException("error.account.archived", HttpStatus.CONFLICT);
        }
        return account;
    }

    private static boolean isAccount(AccountEntity account, UUID accountOid) {
        return account != null && account.getOid().equals(accountOid);
    }

    /**
     * Finds a subcategory that the transaction can use, or returns {@code null} if there is no {@code oid}.
     * The subcategory and its category must both be active.
     */
    private SubcategoryEntity findSubcategory(UUID userOid, UUID subcategoryOid, TransactionEntity transaction) {
        if (subcategoryOid == null) {
            return null;
        }
        SubcategoryEntity subcategory = categoryQueryService.findSubcategoryByOid(userOid, subcategoryOid);
        boolean usable = subcategory.isActive() && subcategory.getCategory().isActive();
        SubcategoryEntity current = transaction.getSubcategory();
        boolean alreadyUsed = current != null && current.getOid().equals(subcategoryOid);
        if (!usable && !alreadyUsed) {
            throw new MPException("error.subcategory.archived", HttpStatus.CONFLICT);
        }
        return subcategory;
    }

    private static MPException badRequest(String messageKey) {
        return new MPException(messageKey, HttpStatus.BAD_REQUEST);
    }
}
