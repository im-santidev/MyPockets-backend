package io.github.imsantidev.mypockets.user.service;

import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IUserCommandService {

    UserEntity create(String firstName, String lastName, String email, String rawPassword, boolean mustChangePassword);
}
