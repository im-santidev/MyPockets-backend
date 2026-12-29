package io.github.imsantidev.mypockets.auth.service;

import org.springframework.security.oauth2.jwt.Jwt;

import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface ITokenService {

    Jwt issueAccessToken(UserEntity user);
}
