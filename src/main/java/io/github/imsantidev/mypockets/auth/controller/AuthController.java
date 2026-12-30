package io.github.imsantidev.mypockets.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.auth.dto.ChangePasswordRequest;
import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RefreshTokenRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.dto.TokenResponse;
import io.github.imsantidev.mypockets.auth.service.IAuthService;
import io.github.imsantidev.mypockets.auth.service.ISessionService;
import io.github.imsantidev.mypockets.auth.service.TokenPair;
import io.github.imsantidev.mypockets.core.config.CurrentUser;
import io.github.imsantidev.mypockets.user.dto.UserDto;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;
    private final ISessionService sessionService;

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        UserEntity user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDto.fromEntity(user));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenPair tokens = authService.login(request);
        return ResponseEntity.ok(TokenResponse.fromTokenPair(tokens));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        TokenPair tokens = sessionService.refresh(request.refreshToken());
        return ResponseEntity.ok(TokenResponse.fromTokenPair(tokens));
    }

    /**
     * Closes one session of the current user. The access token stays valid until it expires.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody RefreshTokenRequest request) {
        sessionService.close(CurrentUser.oid(jwt), request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * Changes the password of the current user, who must log in again afterwards.
     */
    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(CurrentUser.oid(jwt), request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Returns the user identified by the token of the request.
     */
    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal Jwt jwt) {
        UserEntity user = authService.getCurrentUser(CurrentUser.oid(jwt));
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }
}
