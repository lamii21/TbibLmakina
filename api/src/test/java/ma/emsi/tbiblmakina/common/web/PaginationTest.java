package ma.emsi.tbiblmakina.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Set;
import ma.emsi.tbiblmakina.common.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class PaginationTest {

    private static final Set<String> ALLOWED = Set.of("name", "createdAt");

    @Test
    void appliesDefaultSortWhenNoneRequested() {
        Pageable result = Pagination.sanitize(PageRequest.of(2, 10), ALLOWED, Sort.by("name"));

        assertThat(result.getPageNumber()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(10);
        assertThat(result.getSort()).isEqualTo(Sort.by("name"));
    }

    @Test
    void keepsAllowedSort() {
        Pageable result = Pagination.sanitize(PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt")),
                ALLOWED, Sort.by("name"));

        assertThat(result.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void rejectsSortOnUnlistedProperty() {
        assertThatThrownBy(() -> Pagination.sanitize(PageRequest.of(0, 20, Sort.by("passwordHash")),
                ALLOWED, Sort.by("name")))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("INVALID_SORT_PROPERTY");
    }
}
