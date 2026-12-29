package io.github.imsantidev.mypockets.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Credentials of a user. The format is not validated: anything that does not match an account is a failed login.
 */
public record LoginRequest(
        @NotBlank String email,
        @NotBlank String password) {

    /**
     * Leaves the values out, since Spring may log the request body and it contains the password.
     */
    @Override
    public String toString() {
        return "LoginRequest[hidden]";
    }
}
