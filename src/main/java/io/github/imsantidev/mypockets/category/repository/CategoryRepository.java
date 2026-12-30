package io.github.imsantidev.mypockets.category.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import io.github.imsantidev.mypockets.category.entity.CategoryEntity;
import io.github.imsantidev.mypockets.category.entity.SubcategoryEntity;
import jakarta.persistence.LockModeType;

/**
 * Categories are private, so every query must filter by user. Do not use {@code findById}.
 */
public interface CategoryRepository extends JpaRepository<CategoryEntity, UUID> {

    @EntityGraph(attributePaths = "subcategories")
    Optional<CategoryEntity> findByOidAndUserOid(UUID categoryOid, UUID userOid);

    /**
     * Loads the subcategories in the same query, instead of one extra query per category.
     */
    @EntityGraph(attributePaths = "subcategories")
    List<CategoryEntity> findAllByUserOidAndActiveOrderByNameAsc(UUID userOid, boolean active);

    /**
     * Finds a category and locks its row until the transaction ends, so simultaneous changes to its
     * subcategories run one after another.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CategoryEntity> findWithLockByOidAndUserOid(UUID categoryOid, UUID userOid);

    /**
     * Finds a subcategory together with its category, which is the one that knows the user.
     */
    @Query("""
            select s from SubcategoryEntity s
            join fetch s.category c
            where s.oid = :subcategoryOid and c.user.oid = :userOid
            """)
    Optional<SubcategoryEntity> findSubcategoryByOidAndUserOid(UUID subcategoryOid, UUID userOid);

    boolean existsByUserOidAndNameIgnoreCase(UUID userOid, String categoryName);

    boolean existsByUserOidAndNameIgnoreCaseAndOidNot(UUID userOid, String categoryName, UUID categoryOid);
}
