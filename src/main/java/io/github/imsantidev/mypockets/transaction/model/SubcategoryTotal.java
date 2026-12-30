package io.github.imsantidev.mypockets.transaction.model;

import java.math.BigDecimal;
import java.util.UUID;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;

/**
 * Money of one currency in a subcategory. Refunds are already subtracted.
 */
public record SubcategoryTotal(
        AccountCurrency currency,
        UUID categoryOid,
        String categoryName,
        UUID subcategoryOid,
        String subcategoryName,
        BigDecimal total,
        Long transactionCount) {
}
