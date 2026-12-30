package io.github.imsantidev.mypockets.category.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Data needed to create a category. It needs at least one subcategory because transactions require one.
 */
public record CreateCategoryRequest(
        @NotBlank @Size(max = 100) String name,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 100) String> subcategories) {
}
