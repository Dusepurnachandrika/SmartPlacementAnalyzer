package com.smartplacement.student;

import java.util.List;
import org.springframework.data.domain.Page;

public record HistoryPageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious,
        boolean legacyTransitionsMayBeMissing
) {
    public HistoryPageResponse {
        content = List.copyOf(content);
    }

    public static <T> HistoryPageResponse<T> from(Page<?> page, List<T> content) {
        return new HistoryPageResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious(),
                true
        );
    }
}
