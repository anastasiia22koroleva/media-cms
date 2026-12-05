package mediacms.common;

import org.springframework.data.domain.Page;

import java.util.List;

/** Страница списка: свой формат вместо сериализации PageImpl, который Spring не гарантирует. */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
