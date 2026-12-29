package io.github.imsantidev.mypockets.user.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import io.github.imsantidev.mypockets.user.entity.UserEntity;

public interface IUserQueryService {

    Optional<UserEntity> findByEmail(String email);
    UserEntity findByOid(UUID oid);
    boolean existsByEmail(String email);
    Page<UserEntity> getAll(Pageable pageable);

}
