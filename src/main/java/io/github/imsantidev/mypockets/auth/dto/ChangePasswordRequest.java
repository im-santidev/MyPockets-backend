package io.github.imsantidev.mypockets.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data needed to change the password of the current user.
 */
public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, max = 72) String newPassword) {

    /**
     * Leaves the values out, since Spring may log the request body and it contains the passwords.
     */
    @Override
    public String toString() {
        return "ChangePasswordRequest[hidden]";
    }
}
