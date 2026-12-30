package io.github.imsantidev.mypockets.account.dto;

import java.math.BigDecimal;

import io.github.imsantidev.mypockets.core.validation.Money;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Editable data of an account. The type and the currency are left out because they never change.
 */
public record UpdateAccountRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Money BigDecimal initialBalance) {
}
