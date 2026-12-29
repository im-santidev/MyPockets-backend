package io.github.imsantidev.mypockets.auth.service;

import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IAuthService {

    UserEntity register(RegisterRequest request);
}
