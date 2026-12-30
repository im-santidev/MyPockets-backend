package io.github.imsantidev.mypockets.category.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Detail of a category. Create it with {@link CategoryEntity#addSubcategory(String)}.
 */
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "subcategories", uniqueConstraints = @UniqueConstraint(
        name = "uk_subcategories_category_oid_name", columnNames = { "category_oid", "name" }))
public class SubcategoryEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID oid;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_oid", nullable = false, updatable = false)
    private CategoryEntity category;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(nullable = false)
    @Setter
    private boolean active;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    SubcategoryEntity(CategoryEntity category, String name) {
        this.category = category;
        this.active = true;
        setName(name);
    }

    public void setName(String name) {
        this.name = CategoryName.normalize(name);
    }
}
