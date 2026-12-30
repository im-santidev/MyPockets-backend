package io.github.imsantidev.mypockets.auth.service;

import java.util.UUID;

import io.github.imsantidev.mypockets.auth.model.TokenPair;
import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface ISessionService {

    TokenPair open(UserEntity user);
    TokenPair refresh(String refreshToken);
    void close(UUID userOid, String refreshToken);
    void closeAll(UUID userOid);
}
