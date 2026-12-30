package io.github.imsantidev.mypockets.category.service;

import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;

public interface ICategoryCommandService {

    void createDefaults(UUID userOid);
    CategoryEntity create(UUID userOid, String categoryName, List<String> subcategoryNames);
    CategoryEntity rename(UUID userOid, UUID categoryOid, String categoryName);
    CategoryEntity changeStatus(UUID userOid, UUID categoryOid, boolean active);
    SubcategoryEntity addSubcategory(UUID userOid, UUID categoryOid, String subcategoryName);
    SubcategoryEntity renameSubcategory(UUID userOid, UUID categoryOid, UUID subcategoryOid, String subcategoryName);
    SubcategoryEntity changeSubcategoryStatus(UUID userOid, UUID categoryOid, UUID subcategoryOid, boolean active);
}
