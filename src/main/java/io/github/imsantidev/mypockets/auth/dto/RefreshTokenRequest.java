package io.github.imsantidev.mypockets.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Refresh token of the session to renew or close.
 */
public record RefreshTokenRequest(@NotBlank String refreshToken) {

    /**
     * Leaves the value out, since Spring may log the request body and it contains the token.
     */
    @Override
    public String toString() {
        return "RefreshTokenRequest[hidden]";
    }
}
