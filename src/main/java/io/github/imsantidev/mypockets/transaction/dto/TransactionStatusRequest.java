package io.github.imsantidev.mypockets.transaction.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Voids or restores a transaction. It uses {@code Boolean} so that a missing value is an error
 * instead of {@code false}.
 */
public record TransactionStatusRequest(@NotNull Boolean active) {
}
