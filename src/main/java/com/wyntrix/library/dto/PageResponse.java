package com.wyntrix.library.dto;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * One page of a list. Pages are counted from 1 in the API, and a page holds at
 * most MAX_SIZE rows so a request cannot ask for the whole table at once.
 */
public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages) {

    public static final int MAX_SIZE = 500;
    public static final int DEFAULT_SIZE = 25;

    public static <T> PageResponse<T> from(Page<T> result) {
        return new PageResponse<>(
                result.getContent(),
                result.getNumber() + 1,
                result.getSize(),
                result.getTotalElements(),
                Math.max(result.getTotalPages(), 1));
    }

    public static Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 1) - 1;
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return PageRequest.of(safePage, safeSize);
    }
}
