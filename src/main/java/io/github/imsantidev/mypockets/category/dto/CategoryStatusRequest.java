package io.github.imsantidev.mypockets.category.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Archives or restores a category or subcategory. It uses {@code Boolean} so that a missing value is
 * an error instead of {@code false}.
 */
public record CategoryStatusRequest(@NotNull Boolean active) {
}
