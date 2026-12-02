package com.hospital.management.dto;

import org.springframework.data.domain.Page;
import java.util.List;
import java.util.function.Function;

public record LabPageResponse<T>(
    List<T> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public static <E, D> LabPageResponse<D> from(Page<E> pageData, Function<E, D> mapper) {
        return new LabPageResponse<>(
            pageData.getContent().stream().map(mapper).toList(),
            pageData.getNumber(),
            pageData.getSize(),
            pageData.getTotalElements(),
            pageData.getTotalPages()
        );
    }
}
