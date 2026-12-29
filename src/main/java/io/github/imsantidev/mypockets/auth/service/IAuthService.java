package io.github.imsantidev.mypockets.auth.service;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IAuthService {

    UserEntity register(RegisterRequest request);
    Jwt login(LoginRequest request);
    UserEntity getCurrentUser(UUID userOid);
}
