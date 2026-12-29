package com.parkinggarage.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/** One page of a list, with the total so that callers know whether to ask for more. */
public record PageResponse<T>(
        @Schema(description = "The rows on this page") List<T> items,
        @Schema(description = "Number of this page. The first is 0", example = "0") int page,
        @Schema(description = "Most rows a page can hold", example = "100") int size,
        @Schema(description = "All matches, on all pages", example = "48") long total) {

    public static final int MAX_SIZE = 500;

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> toResponse) {
        return new PageResponse<>(page.getContent().stream().map(toResponse).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    /** Keeps the size within limits, so one request cannot ask for the whole database. */
    public static PageRequest request(int page, int size, Sort sort) {
        PageRequest wanted = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE), sort);
        // The database layer counts the rows to skip in an int.
        if (wanted.getOffset() > Integer.MAX_VALUE) {
            throw ApiException.badRequest("invalid_request", "There is no page this far away. Use a lower page number.");
        }
        return wanted;
    }
}
