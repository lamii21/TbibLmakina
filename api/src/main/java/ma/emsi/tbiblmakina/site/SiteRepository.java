package ma.emsi.tbiblmakina.site;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SiteRepository extends JpaRepository<Site, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);

    @Query("""
            select s from Site s
            where (:q is null
                   or lower(s.name) like lower(concat('%', cast(:q as string), '%'))
                   or lower(s.code) like lower(concat('%', cast(:q as string), '%'))
                   or lower(s.city) like lower(concat('%', cast(:q as string), '%')))
            """)
    Page<Site> search(@Param("q") String q, Pageable pageable);
}
