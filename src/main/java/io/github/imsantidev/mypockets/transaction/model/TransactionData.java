package io.github.imsantidev.mypockets.transaction.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import io.github.imsantidev.mypockets.transaction.entity.TransactionType;

/**
 * Editable data of a transaction, used to create it or to replace it completely.
 */
public record TransactionData(
        TransactionType type,
        UUID sourceAccountOid,
        UUID destinationAccountOid,
        UUID subcategoryOid,
        BigDecimal amount,
        BigDecimal destinationAmount,
        LocalDate date,
        String description) {
}
