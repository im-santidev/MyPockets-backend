package io.github.imsantidev.mypockets.transaction.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.model.AccountMovementTotal;
import jakarta.persistence.LockModeType;

/**
 * Transactions are private, so every query must filter by user. Do not use {@code findById}.
 */
public interface TransactionRepository
        extends JpaRepository<TransactionEntity, UUID>, JpaSpecificationExecutor<TransactionEntity> {

    @EntityGraph(attributePaths = { "sourceAccount", "destinationAccount", "subcategory.category" })
    Optional<TransactionEntity> findByOidAndUserOid(UUID transactionOid, UUID userOid);

    /**
     * Finds a transaction and locks its row until the database transaction ends, so simultaneous changes
     * run one after another.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TransactionEntity> findWithLockByOidAndUserOid(UUID transactionOid, UUID userOid);

    /**
     * Loads the accounts and categories in the same query, instead of extra queries per transaction.
     */
    @EntityGraph(attributePaths = { "sourceAccount", "destinationAccount", "subcategory.category" })
    @Override
    Page<TransactionEntity> findAll(Specification<TransactionEntity> specification, Pageable pageable);

    /**
     * Adds up the movements of each account until the given day, inclusive. A transfer appears once per
     * account: it adds to the destination and subtracts from the source. Accounts without movements are
     * not returned.
     */
    @Query("""
            select new io.github.imsantidev.mypockets.transaction.model.AccountMovementTotal(
                a.oid,
                sum(case when t.destinationAccount.oid = a.oid
                    then coalesce(t.destinationAmount, t.amount)
                    else -t.amount end))
            from TransactionEntity t
            join AccountEntity a on a.oid = t.sourceAccount.oid or a.oid = t.destinationAccount.oid
            where t.user.oid = :userOid
                and a.user.oid = :userOid
                and t.active = true
                and t.date <= :date
            group by a.oid
            """)
    List<AccountMovementTotal> sumMovementsByAccount(UUID userOid, LocalDate date);
}
