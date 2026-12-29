package io.github.imsantidev.mypockets.auth.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.dto.TokenResponse;
import io.github.imsantidev.mypockets.auth.service.IAuthService;
import io.github.imsantidev.mypockets.user.dto.UserDto;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final IAuthService authService;

    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest request) {
        UserEntity user = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDto.fromEntity(user));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        Jwt accessToken = authService.login(request);
        return ResponseEntity.ok(TokenResponse.fromJwt(accessToken));
    }

    /**
     * Returns the user identified by the token of the request.
     */
    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal Jwt jwt) {
        UserEntity user = authService.getCurrentUser(UUID.fromString(jwt.getSubject()));
        return ResponseEntity.ok(UserDto.fromEntity(user));
    }
}
