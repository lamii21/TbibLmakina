package ma.emsi.tbiblmakina.common.web;

import java.util.Set;
import ma.emsi.tbiblmakina.common.error.ApiException;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Tri générique sécurisé : seules les propriétés listées par l'endpoint sont acceptées
 * (pas de tri sur des champs internes comme password_hash). Taille max : voir
 * {@code spring.data.web.pageable.max-page-size}.
 */
public final class Pagination {

    private Pagination() {
    }

    public static Pageable sanitize(Pageable pageable, Set<String> allowedProperties, Sort defaultSort) {
        for (Sort.Order order : pageable.getSort()) {
            if (!allowedProperties.contains(order.getProperty())) {
                throw ApiException.badRequest(ErrorCodes.INVALID_SORT_PROPERTY,
                        "Sorting by '" + order.getProperty() + "' is not allowed. Allowed: " + allowedProperties);
            }
        }
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : defaultSort;
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }
}
