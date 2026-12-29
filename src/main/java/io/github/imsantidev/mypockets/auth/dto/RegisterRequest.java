package io.github.imsantidev.mypockets.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data needed to create an account. It has no role on purpose: every registered user is a regular user.
 */
public record RegisterRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password) {

    /**
     * Leaves the values out, since Spring may log the request body and it contains the password.
     */
    @Override
    public String toString() {
        return "RegisterRequest[hidden]";
    }
}
