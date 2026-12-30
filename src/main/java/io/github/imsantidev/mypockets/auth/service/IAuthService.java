package io.github.imsantidev.mypockets.auth.service;

import java.util.UUID;

import io.github.imsantidev.mypockets.auth.dto.ChangePasswordRequest;
import io.github.imsantidev.mypockets.auth.dto.LoginRequest;
import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.model.TokenPair;
import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IAuthService {

    UserEntity register(RegisterRequest request);
    TokenPair login(LoginRequest request);
    UserEntity getCurrentUser(UUID userOid);
    void changePassword(UUID userOid, ChangePasswordRequest request);
}
