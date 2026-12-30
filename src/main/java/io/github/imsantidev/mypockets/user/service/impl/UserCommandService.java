package io.github.imsantidev.mypockets.user.service.impl;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.Session;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import io.github.imsantidev.mypockets.core.config.exception.MPException;
import io.github.imsantidev.mypockets.user.entity.UserEntity;
import io.github.imsantidev.mypockets.user.entity.UserRole;
import io.github.imsantidev.mypockets.user.repository.UserRepository;
import io.github.imsantidev.mypockets.user.service.IUserCommandService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserCommandService implements IUserCommandService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final UserRole DEFAULT_ROLE = UserRole.USER;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    /**
     * Locks the user until the transaction of the caller ends and returns its current data. Changes that
     * must run one after another for the same user take this lock before any other, so they never block
     * each other.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    @Override
    public UserEntity lock(UUID userOid) {
        return findAndLock(userOid);
    }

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

    /**
     * Counts a wrong password and locks the account when the limit is reached. Attempts made during the
     * lock are ignored, and the count starts again once it ends. It runs in its own transaction, so the
     * attempt is saved even if the caller fails afterwards.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Override
    public void registerFailedAttempt(UUID userOid) {
        Instant now = Instant.now();
        UserEntity user = findAndLock(userOid);
        if (user.isLocked(now)) {
            return;
        }

        boolean previousLockEnded = user.getLockedUntil() != null;
        int attempts = previousLockEnded ? 1 : user.getFailedAttempts() + 1;
        user.setFailedAttempts(attempts);
        user.setLockedUntil(attempts >= MAX_FAILED_ATTEMPTS ? now.plus(LOCK_DURATION) : null);
    }

    /**
     * Clears the failed attempts after a correct password. The lock is checked again here because
     * simultaneous requests may have locked the account in the meantime.
     *
     * @return {@code false} if the account is locked, so the password must not be accepted
     */
    @Transactional
    @Override
    public boolean registerSuccessfulAttempt(UUID userOid) {
        UserEntity user = findAndLock(userOid);
        if (user.isLocked(Instant.now())) {
            return false;
        }
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        return true;
    }

    /**
     * Saves a password chosen by the user, who no longer needs to change it.
     */
    @Transactional
    @Override
    public void changePassword(UUID userOid, String newRawPassword) {
        String passwordHash = getHashPassword(newRawPassword);
        UserEntity user = findAndLock(userOid);
        user.setPasswordHash(passwordHash);
        user.setMustChangePassword(false);
    }

    /**
     * Locks the row of the user until the transaction ends and reloads it, since the request may
     * already hold an older copy. That copy may come from a read-only transaction, in which case Hibernate
     * would silently ignore the changes, so it is made modifiable first. Pending changes are saved before
     * reloading, or locking the same user twice in a transaction would discard them.
     */
    private UserEntity findAndLock(UUID userOid) {
        UserEntity user = userRepository.findById(userOid)
                .orElseThrow(() -> new MPException("error.user.notFound", HttpStatus.NOT_FOUND));
        entityManager.unwrap(Session.class).setReadOnly(user, false);
        entityManager.flush();
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return user;
    }

    private String getHashPassword(String rawPassword) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new MPException("error.user.passwordTooLong", HttpStatus.BAD_REQUEST);
        }
        return passwordEncoder.encode(rawPassword);
    }
}
