package io.github.imsantidev.mypockets.core.dto;

import java.util.List;

import org.springframework.data.domain.Page;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * PageResponse is a generic class that represents a paginated response.
 * It contains the content of the current page, the page number, the size of the page,
 * the total number of elements, and the total number of pages.
 *
 * @param <T> the type of the content in the page
 */
@Getter
@Setter
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

}