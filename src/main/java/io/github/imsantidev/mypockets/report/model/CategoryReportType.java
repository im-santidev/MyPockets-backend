package io.github.imsantidev.mypockets.report.model;

import java.util.Set;

import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Money that a category report shows. Incomes and expenses are never mixed, because the same category
 * can have both.
 */
@Getter
@RequiredArgsConstructor
public enum CategoryReportType {
    INCOME(Set.of(TransactionType.INCOME)),
    EXPENSE(Set.of(TransactionType.EXPENSE, TransactionType.REFUND));

    private final Set<TransactionType> transactionTypes;
}
