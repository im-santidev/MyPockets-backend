package io.github.imsantidev.mypockets.core.config;

import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import io.github.imsantidev.mypockets.core.config.exception.MPException;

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
     * the newest comes first. A field outside the list or a page that no query could reach is a 400.
     *
     * @param sortableFields fields that the client can sort by; one of a related record uses a dot, such as
     *        {@code subcategory.name}
     */
    public static Pageable of(Pageable pageable, Set<String> sortableFields) {
        boolean validFields = pageable.getSort().stream()
                .allMatch(order -> sortableFields.contains(order.getProperty()));
        if (!validFields || pageable.getOffset() > Integer.MAX_VALUE) {
            throw new MPException("error.request.invalid", HttpStatus.BAD_REQUEST);
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort().and(TIEBREAKER));
    }
}
