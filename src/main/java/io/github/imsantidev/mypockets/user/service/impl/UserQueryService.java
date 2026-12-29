package io.github.imsantidev.mypockets.user.service.impl;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.repository.UserRepository;
import io.github.imsantidev.mypockets.user.service.IUserQueryService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserQueryService implements IUserQueryService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    @Override
    public Optional<UserEntity> findByEmail(String email) {
        String normalizedEmail = UserEntity.normalizeEmail(email);
        return userRepository.findByEmail(normalizedEmail);
    }

    @Transactional(readOnly = true)
    @Override
    public UserEntity findByOid(UUID oid) {

        Optional<UserEntity> user = userRepository.findById(oid);
        return user.orElseThrow(() -> new MPException("error.user.notFound", HttpStatus.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsByEmail(String email) {
        String normalizedEmail = UserEntity.normalizeEmail(email);
        return userRepository.existsByEmail(normalizedEmail);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<UserEntity> getAll(Pageable pageable) {
        Page<UserEntity> userPage = userRepository.findAll(pageable);
        return userPage;
    }
}
