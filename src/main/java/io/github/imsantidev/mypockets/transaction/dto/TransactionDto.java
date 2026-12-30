package io.github.imsantidev.mypockets.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.entity.TransactionType;

/**
 * Transaction with the names of its accounts and category, so the client needs no extra requests.
 */
public record TransactionDto(
        UUID oid,
        TransactionType type,
        AccountSummary sourceAccount,
        AccountSummary destinationAccount,
        SubcategorySummary subcategory,
        BigDecimal amount,
        BigDecimal destinationAmount,
        LocalDate date,
        String description,
        boolean active,
        Instant createdAt) {

    public record AccountSummary(UUID oid, String name, AccountCurrency currency) {

        private static AccountSummary fromEntity(AccountEntity account) {
            return account == null ? null
                    : new AccountSummary(account.getOid(), account.getName(), account.getCurrency());
        }
    }

    public record SubcategorySummary(UUID oid, String name, UUID categoryOid, String categoryName) {

        private static SubcategorySummary fromEntity(SubcategoryEntity subcategory) {
            return subcategory == null ? null
                    : new SubcategorySummary(subcategory.getOid(), subcategory.getName(),
                            subcategory.getCategory().getOid(), subcategory.getCategory().getName());
        }
    }

    public static TransactionDto fromEntity(TransactionEntity transaction) {
        return new TransactionDto(
                transaction.getOid(),
                transaction.getType(),
                AccountSummary.fromEntity(transaction.getSourceAccount()),
                AccountSummary.fromEntity(transaction.getDestinationAccount()),
                SubcategorySummary.fromEntity(transaction.getSubcategory()),
                transaction.getAmount(),
                transaction.getDestinationAmount(),
                transaction.getDate(),
                transaction.getDescription(),
                transaction.isActive(),
                transaction.getCreatedAt());
    }
}
