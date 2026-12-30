package com.ecopizza.shared.domain.valueobject;

import java.util.List;

public record PageResult<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResult<T> of(List<T> content, int page, int size, long totalElements) {
        int safeSize = Math.max(1, size);
        int totalPages = (int) Math.ceil((double) totalElements / safeSize);
        return new PageResult<>(content == null ? List.of() : List.copyOf(content), page, size, totalElements, totalPages);
    }
}
