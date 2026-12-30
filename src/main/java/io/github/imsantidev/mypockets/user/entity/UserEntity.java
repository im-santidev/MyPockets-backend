package io.github.imsantidev.mypockets.user.entity;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID oid;

    @Column(name = "first_name", length = 100, nullable = false)
    @Setter
    private String firstName;

    @Column(name = "last_name", length = 100, nullable = false)
    @Setter
    private String lastName;

    @Column(length = 254, nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", length = 255, nullable = false)
    @Setter
    private String passwordHash;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt; 

    @Column(length = 50, nullable = false)
    @Enumerated(EnumType.STRING)
    private UserRole role;

    @Column(name = "active", nullable = false)
    @Setter
    private boolean active;

    @Column(name = "must_change_password", nullable = false)
    @Setter
    private boolean mustChangePassword;

    @Column(name = "failed_attempts", nullable = false)
    @Setter
    private int failedAttempts;

    @Column(name = "locked_until")
    @Setter
    private Instant lockedUntil;

    @Column(name = "updated_at",nullable = false)
    @UpdateTimestamp
    private Instant updatedAt;


    @Builder
    private UserEntity(String firstName, String lastName, String email,
            String passwordHash, UserRole role, boolean mustChangePassword) {
        this.firstName = firstName;
        this.email = normalizeEmail(email);
        this.active = true;
        this.lastName = lastName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
    }

    public static String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isLocked(Instant moment) {
        return lockedUntil != null && lockedUntil.isAfter(moment);
    }

    public void setEmail(String email) {
        this.email = normalizeEmail(email);
    }

}
