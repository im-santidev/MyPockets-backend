package io.github.imsantidev.mypockets.account.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import io.github.imsantidev.mypockets.account.entity.AccountEntity;
import jakarta.persistence.LockModeType;

/**
 * Accounts are private, so every query must filter by user. Do not use {@code findById}.
 */
public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    Optional<AccountEntity> findByOidAndUserOid(UUID accountOid, UUID userOid);

    /**
     * Finds an account and locks its row until the transaction ends, so simultaneous changes run one
     * after another.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountEntity> findWithLockByOidAndUserOid(UUID accountOid, UUID userOid);

    List<AccountEntity> findAllByUserOidAndActiveOrderByNameAsc(UUID userOid, boolean active);

    boolean existsByUserOidAndNameIgnoreCase(UUID userOid, String name);

    boolean existsByUserOidAndNameIgnoreCaseAndOidNot(UUID userOid, String name, UUID accountOid);
}
