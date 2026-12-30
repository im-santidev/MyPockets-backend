package io.github.imsantidev.mypockets.account.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Archives or restores an account. It uses {@code Boolean} so that a missing value is an error
 * instead of {@code false}.
 */
public record UpdateAccountStatusRequest(@NotNull Boolean active) {
}
