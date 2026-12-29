package com.parkinggarage.common;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** One page of a list, with the total so that callers know whether to ask for more. */
public record PageResponse<T>(List<T> items, int page, int size, long total) {

    public static final int MAX_SIZE = 500;

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> toResponse) {
        return new PageResponse<>(page.getContent().stream().map(toResponse).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    /** Keeps the size within limits, so one request cannot ask for the whole database. */
    public static PageRequest request(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE), sort);
    }
}
