package io.github.imsantidev.mypockets.account.dto;

import java.math.BigDecimal;

import io.github.imsantidev.mypockets.account.entity.AccountCurrency;
import io.github.imsantidev.mypockets.account.entity.AccountType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull AccountType type,
        @NotNull AccountCurrency currency,
        @NotNull @Digits(integer = 17, fraction = 2) BigDecimal initialBalance) {
}
