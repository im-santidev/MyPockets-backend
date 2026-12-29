package io.github.imsantidev.mypockets.auth.service.impl;

import org.springframework.stereotype.Service;

import io.github.imsantidev.mypockets.auth.dto.RegisterRequest;
import io.github.imsantidev.mypockets.auth.service.IAuthService;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

    private final IUserCommandService userCommandService;

    /**
     * Creates the account of a new user, who does not need to change the password because they chose it.
     */
    @Override
    public UserEntity register(RegisterRequest request) {
        return userCommandService.create(
                request.firstName(), request.lastName(), request.email(), request.password(), false);
    }
}
