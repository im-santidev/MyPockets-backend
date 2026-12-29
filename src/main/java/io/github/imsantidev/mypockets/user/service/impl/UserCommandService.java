package io.github.imsantidev.mypockets.user.service.impl;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.entity.UserRole;
import io.github.imsantidev.mypockets.user.repository.UserRepository;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserCommandService implements IUserCommandService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final UserRole DEFAULT_ROLE = UserRole.USER;

    @Transactional
    @Override
    public UserEntity create(String firstName, String lastName, String email, String rawPassword, boolean mustChangePassword) {
        String normalizedEmail = UserEntity.normalizeEmail(email);
        boolean emailExists = userRepository.existsByEmail(normalizedEmail);
        if (emailExists) {
            throw new MPException("error.user.emailExists", HttpStatus.CONFLICT);
        }
        String passwordHash = getHashPassword(rawPassword);
        UserEntity user = UserEntity.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(normalizedEmail)
                .passwordHash(passwordHash)
                .role(DEFAULT_ROLE)
                .mustChangePassword(mustChangePassword)
                .build();
        return userRepository.save(user);
    }

    private String getHashPassword(String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new MPException("error.user.passwordTooLong", HttpStatus.BAD_REQUEST);
        }
        return passwordEncoder.encode(rawPassword);
    }
}
