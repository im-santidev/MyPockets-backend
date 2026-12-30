package io.github.imsantidev.mypockets.category.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;

/**
 * Category with all its subcategories, including the archived ones.
 */
public record CategoryDto(
        UUID oid,
        String name,
        boolean active,
        List<SubcategoryDto> subcategories,
        Instant createdAt) {

    public static CategoryDto fromEntity(CategoryEntity category) {
        return new CategoryDto(
                category.getOid(),
                category.getName(),
                category.isActive(),
                category.getSubcategories().stream().map(SubcategoryDto::fromEntity).toList(),
                category.getCreatedAt());
    }
}
