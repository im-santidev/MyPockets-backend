package io.github.imsantidev.mypockets.core.config;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Makes the order of a paged query always the same. Without a tiebreaker, records with the same value
 * could appear on two pages or on none.
 */
public final class StableSort {

    private static final Sort TIEBREAKER = Sort.by(Sort.Direction.DESC, "oid");

    private StableSort() {
    }

    /**
     * Adds the {@code oid} at the end of the requested order. It is a UUID v7, so among equal records
     * the newest comes first.
     */
    public static Pageable of(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort().and(TIEBREAKER));
    }
}
