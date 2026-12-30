package io.github.imsantidev.mypockets.category.service.impl;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.category.repository.CategoryRepository;
import io.github.imsantidev.mypockets.category.service.ICategoryQueryService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoryQueryService implements ICategoryQueryService {

    private final CategoryRepository categoryRepository;

    /**
     * Finds a category of the user. A category of another user is reported as not found, so the
     * result never reveals that it exists.
     */
    @Transactional(readOnly = true)
    @Override
    public CategoryEntity findByOid(UUID userOid, UUID categoryOid) {
        return categoryRepository.findByOidAndUserOid(categoryOid, userOid)
                .orElseThrow(() -> new MPException("error.category.notFound", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    @Override
    public List<CategoryEntity> getAll(UUID userOid, boolean active) {
        return categoryRepository.findAllByUserOidAndActiveOrderByNameAsc(userOid, active);
    }

    /**
     * Finds a subcategory of the user without knowing its category, which is loaded with it.
     */
    @Transactional(readOnly = true)
    @Override
    public SubcategoryEntity findSubcategoryByOid(UUID userOid, UUID subcategoryOid) {
        return categoryRepository.findSubcategoryByOidAndUserOid(subcategoryOid, userOid)
                .orElseThrow(() -> new MPException("error.subcategory.notFound", HttpStatus.NOT_FOUND));
    }
}
