package io.github.imsantidev.mypockets.category.service;

import java.util.List;
import java.util.UUID;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;

public interface ICategoryQueryService {

    CategoryEntity findByOid(UUID userOid, UUID categoryOid);
    List<CategoryEntity> getAll(UUID userOid, boolean active);
}
