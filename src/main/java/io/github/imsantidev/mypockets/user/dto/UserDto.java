package io.github.imsantidev.mypockets.user.dto;

import java.time.Instant;
import java.util.UUID;

import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.entity.UserRole;

/**
 * Public representation of a user. Credentials and lockout data are
 * intentionally left out.
 */
public record UserDto(
        UUID oid,
        String firstName,
        String lastName,
        String email,
        UserRole role,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        boolean mustChangePassword) {

    public static UserDto fromEntity(UserEntity user) {
        return new UserDto(
                user.getOid(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.isMustChangePassword());
    }
}
