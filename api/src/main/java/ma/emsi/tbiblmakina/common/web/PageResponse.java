package ma.emsi.tbiblmakina.common.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Format de pagination commun à toutes les listes de l'API. */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        List<String> sort) {

    public static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        List<String> sort = page.getSort().stream()
                .map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase())
                .toList();
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                sort);
    }
}
