package com.ecopizza.shared.api;

import com.ecopizza.shared.domain.valueobject.PageResult;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PageResponseDTO<T> {
    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;

    public static <T> PageResponseDTO<T> from(PageResult<?> pageResult, List<T> content) {
        int totalPages = pageResult.totalPages();
        return new PageResponseDTO<>(
            content,
            pageResult.page() + 1,
            pageResult.size(),
            pageResult.totalElements(),
            totalPages,
            pageResult.page() == 0,
            totalPages == 0 || pageResult.page() >= totalPages - 1
        );
    }

    public static <T> PageResponseDTO<T> from(PageResult<T> pageResult) {
        return from(pageResult, pageResult.content());
    }
}
