package io.github.imsantidev.mypockets.transaction.model;

import java.time.LocalDate;
import java.util.UUID;

import io.github.imsantidev.mypockets.transaction.entity.TransactionType;

/**
 * Conditions to search transactions. Every {@code null} condition is ignored, and both dates are inclusive.
 *
 * @param accountOid account of the transaction, either as source or as destination
 */
public record TransactionFilter(
        LocalDate from,
        LocalDate to,
        TransactionType type,
        UUID accountOid,
        UUID categoryOid,
        UUID subcategoryOid,
        boolean active) {
}
