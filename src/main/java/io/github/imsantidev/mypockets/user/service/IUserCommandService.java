package io.github.imsantidev.mypockets.user.service;

import java.util.UUID;

import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IUserCommandService {

    UserEntity lock(UUID userOid);
    UserEntity create(String firstName, String lastName, String email, String rawPassword, boolean mustChangePassword);
    void registerFailedAttempt(UUID userOid);
    boolean registerSuccessfulAttempt(UUID userOid);
    void changePassword(UUID userOid, String newRawPassword);
}
