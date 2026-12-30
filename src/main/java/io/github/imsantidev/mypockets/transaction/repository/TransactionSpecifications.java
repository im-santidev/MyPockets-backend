package io.github.imsantidev.mypockets.transaction.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.domain.Specification;

import io.github.imsantidev.mypockets.transaction.entity.TransactionEntity;
import io.github.imsantidev.mypockets.transaction.model.TransactionFilter;
import jakarta.persistence.criteria.Predicate;

/**
 * Builds the search conditions of transactions.
 */
public final class TransactionSpecifications {

    private TransactionSpecifications() {
    }

    /**
     * Matches the transactions of the user that meet every condition present in the filter.
     */
    public static Specification<TransactionEntity> matching(UUID userOid, TransactionFilter filter) {
        return (transaction, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(builder.equal(transaction.get("user").get("oid"), userOid));
            conditions.add(builder.equal(transaction.get("active"), filter.active()));
            if (filter.from() != null) {
                conditions.add(builder.greaterThanOrEqualTo(transaction.get("date"), filter.from()));
            }
            if (filter.to() != null) {
                conditions.add(builder.lessThanOrEqualTo(transaction.get("date"), filter.to()));
            }
            if (filter.type() != null) {
                conditions.add(builder.equal(transaction.get("type"), filter.type()));
            }
            if (filter.accountOid() != null) {
                conditions.add(builder.or(
                        builder.equal(transaction.get("sourceAccount").get("oid"), filter.accountOid()),
                        builder.equal(transaction.get("destinationAccount").get("oid"), filter.accountOid())));
            }
            if (filter.categoryOid() != null) {
                conditions.add(builder.equal(
                        transaction.get("subcategory").get("category").get("oid"), filter.categoryOid()));
            }
            if (filter.subcategoryOid() != null) {
                conditions.add(builder.equal(transaction.get("subcategory").get("oid"), filter.subcategoryOid()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }
}
