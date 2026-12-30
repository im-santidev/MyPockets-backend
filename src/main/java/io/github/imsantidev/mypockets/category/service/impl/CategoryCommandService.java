package io.github.imsantidev.mypockets.category.service.impl;

import java.util.List;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;
import io.github.imsantidev.mypockets.category.entity.CategoryName;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import io.github.imsantidev.mypockets.category.repository.CategoryRepository;
import io.github.imsantidev.mypockets.category.service.ICategoryCommandService;
import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;
import lombok.RequiredArgsConstructor;

/**
 * Changes the categories of a user and their subcategories. Names are unique ignoring case, including
 * archived ones: categories per user, and subcategories per category. The database only rejects identical
 * names, so the user is locked before checking the name of a category, and the category before checking
 * the name of a subcategory.
 */
@Service
@RequiredArgsConstructor
public class CategoryCommandService implements ICategoryCommandService {

    private final CategoryRepository categoryRepository;
    private final IUserQueryService userQueryService;
    private final IUserCommandService userCommandService;

    /**
     * Gives a new user the starter categories.
     */
    @Transactional
    @Override
    public void createDefaults(UUID userOid) {
        UserEntity user = userQueryService.findByOid(userOid);
        List<CategoryEntity> categories = DefaultCategories.SUBCATEGORIES_BY_CATEGORY.entrySet().stream()
                .map(entry -> build(user, entry.getKey(), entry.getValue()))
                .toList();
        categoryRepository.saveAll(categories);
    }

    @Transactional
    @Override
    public CategoryEntity create(UUID userOid, String categoryName, List<String> subcategoryNames) {
        UserEntity user = userCommandService.lock(userOid);
        if (categoryRepository.existsByUserOidAndNameIgnoreCase(userOid, CategoryName.normalize(categoryName))) {
            throw categoryNameExists();
        }
        return categoryRepository.save(build(user, categoryName, subcategoryNames));
    }

    @Transactional
    @Override
    public CategoryEntity rename(UUID userOid, UUID categoryOid, String categoryName) {
        userCommandService.lock(userOid);
        CategoryEntity category = findAndLock(userOid, categoryOid);
        if (categoryRepository.existsByUserOidAndNameIgnoreCaseAndOidNot(
                userOid, CategoryName.normalize(categoryName), categoryOid)) {
            throw categoryNameExists();
        }
        category.setName(categoryName);
        return category;
    }

    /**
     * Archives or restores a category. The status of its subcategories does not change.
     */
    @Transactional
    @Override
    public CategoryEntity changeStatus(UUID userOid, UUID categoryOid, boolean active) {
        CategoryEntity category = findAndLock(userOid, categoryOid);
        category.setActive(active);
        return category;
    }

    @Transactional
    @Override
    public SubcategoryEntity addSubcategory(UUID userOid, UUID categoryOid, String subcategoryName) {
        CategoryEntity category = findAndLock(userOid, categoryOid);
        validateSubcategoryName(category, subcategoryName, null);
        return category.addSubcategory(subcategoryName);
    }

    @Transactional
    @Override
    public SubcategoryEntity renameSubcategory(UUID userOid, UUID categoryOid, UUID subcategoryOid,
            String subcategoryName) {
        CategoryEntity category = findAndLock(userOid, categoryOid);
        SubcategoryEntity subcategory = findSubcategory(category, subcategoryOid);
        validateSubcategoryName(category, subcategoryName, subcategory);
        subcategory.setName(subcategoryName);
        return subcategory;
    }

    /**
     * Archives or restores a subcategory. The last active one cannot be archived, since transactions
     * could no longer use the category.
     */
    @Transactional
    @Override
    public SubcategoryEntity changeSubcategoryStatus(UUID userOid, UUID categoryOid, UUID subcategoryOid,
            boolean active) {
        CategoryEntity category = findAndLock(userOid, categoryOid);
        SubcategoryEntity subcategory = findSubcategory(category, subcategoryOid);
        boolean othersActive = category.getSubcategories().stream()
                .anyMatch(other -> other != subcategory && other.isActive());
        if (!active && !othersActive) {
            throw new MPException("error.subcategory.lastActive", HttpStatus.CONFLICT);
        }
        subcategory.setActive(active);
        return subcategory;
    }

    private static CategoryEntity build(UserEntity user, String categoryName, List<String> subcategoryNames) {
        CategoryEntity category = new CategoryEntity(user, categoryName);
        for (String subcategoryName : subcategoryNames) {
            validateSubcategoryName(category, subcategoryName, null);
            category.addSubcategory(subcategoryName);
        }
        return category;
    }

    /**
     * Loads the category and its subcategories inside the current transaction. It does not use the query
     * service because entities loaded in a read-only transaction would silently lose their changes.
     */
    private CategoryEntity findAndLock(UUID userOid, UUID categoryOid) {
        CategoryEntity category = categoryRepository.findWithLockByOidAndUserOid(categoryOid, userOid)
                .orElseThrow(() -> new MPException("error.category.notFound", HttpStatus.NOT_FOUND));
        Hibernate.initialize(category.getSubcategories());
        return category;
    }

    private static SubcategoryEntity findSubcategory(CategoryEntity category, UUID subcategoryOid) {
        return category.getSubcategories().stream()
                .filter(subcategory -> subcategory.getOid().equals(subcategoryOid))
                .findFirst()
                .orElseThrow(() -> new MPException("error.subcategory.notFound", HttpStatus.NOT_FOUND));
    }

    /**
     * Rejects a name already used in the category.
     *
     * @param renamed subcategory that is being renamed and may keep its name, or {@code null} if it is new
     */
    private static void validateSubcategoryName(CategoryEntity category, String subcategoryName,
            SubcategoryEntity renamed) {
        String normalizedName = CategoryName.normalize(subcategoryName);
        boolean nameExists = category.getSubcategories().stream()
                .anyMatch(other -> other != renamed && other.getName().equalsIgnoreCase(normalizedName));
        if (nameExists) {
            throw new MPException("error.subcategory.nameExists", HttpStatus.CONFLICT);
        }
    }

    private static MPException categoryNameExists() {
        return new MPException("error.category.nameExists", HttpStatus.CONFLICT);
    }
}
