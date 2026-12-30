package io.github.imsantidev.mypockets.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import io.github.imsantidev.mypockets.auth.entity.RefreshTokenEntity;
import jakarta.persistence.LockModeType;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {

    /**
     * Finds a token and locks its row until the transaction ends, so two simultaneous requests
     * cannot use the same token.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    /**
     * Finds the owner of a token without loading or locking the token.
     */
    @Query("select t.user.oid from RefreshTokenEntity t where t.tokenHash = :tokenHash")
    Optional<UUID> findUserOidByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("delete from RefreshTokenEntity t where t.user.oid = :userOid")
    void deleteAllByUserOid(@Param("userOid") UUID userOid);
}
