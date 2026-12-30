package io.github.imsantidev.mypockets.transaction.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import io.github.imsantidev.mypockets.transaction.entity.TransactionType;
import io.github.imsantidev.mypockets.transaction.model.TransactionData;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Data to create or replace a transaction. The accounts, the subcategory and the destination amount
 * are optional here because they depend on the type.
 */
public record TransactionRequest(
        @NotNull TransactionType type,
        UUID sourceAccountOid,
        UUID destinationAccountOid,
        UUID subcategoryOid,
        @NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @Positive @Digits(integer = 17, fraction = 2) BigDecimal destinationAmount,
        @NotNull LocalDate date,
        @Size(max = 255) String description) {

    public TransactionData toData() {
        return new TransactionData(type, sourceAccountOid, destinationAccountOid, subcategoryOid, amount,
                destinationAmount, date, description);
    }
}
