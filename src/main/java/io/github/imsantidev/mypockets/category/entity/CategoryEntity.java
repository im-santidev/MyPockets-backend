package io.github.imsantidev.mypockets.category.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import io.github.imsantidev.mypockets.user.entity.UserEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tag that a user puts on transactions. It has no income or expense type: each user decides how to
 * use it. Categories are archived instead of deleted.
 */
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "categories", uniqueConstraints = @UniqueConstraint(
        name = "uk_categories_user_oid_name", columnNames = { "user_oid", "name" }))
public class CategoryEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID oid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_oid", nullable = false, updatable = false)
    private UserEntity user;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(nullable = false)
    @Setter
    private boolean active;

    /**
     * Saved together with the category, so they need no repository of their own.
     */
    @OneToMany(mappedBy = "category", cascade = CascadeType.PERSIST)
    @OrderBy("name ASC")
    private List<SubcategoryEntity> subcategories = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public CategoryEntity(UserEntity user, String name) {
        this.user = user;
        this.active = true;
        setName(name);
    }

    public void setName(String name) {
        this.name = CategoryName.normalize(name);
    }

    public SubcategoryEntity addSubcategory(String subcategoryName) {
        SubcategoryEntity subcategory = new SubcategoryEntity(this, subcategoryName);
        subcategories.add(subcategory);
        return subcategory;
    }
}
