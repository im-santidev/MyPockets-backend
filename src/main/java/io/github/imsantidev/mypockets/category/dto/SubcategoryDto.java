package io.github.imsantidev.mypockets.category.dto;

import java.time.Instant;
import java.util.UUID;

import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;

public record SubcategoryDto(
        UUID oid,
        String name,
        boolean active,
        Instant createdAt) {

    public static SubcategoryDto fromEntity(SubcategoryEntity subcategory) {
        return new SubcategoryDto(
                subcategory.getOid(),
                subcategory.getName(),
                subcategory.isActive(),
                subcategory.getCreatedAt());
    }
}
