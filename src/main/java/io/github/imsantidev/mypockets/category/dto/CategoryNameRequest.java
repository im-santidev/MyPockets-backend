package io.github.imsantidev.mypockets.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Name of a category or subcategory.
 */
public record CategoryNameRequest(@NotBlank @Size(max = 100) String name) {
}
