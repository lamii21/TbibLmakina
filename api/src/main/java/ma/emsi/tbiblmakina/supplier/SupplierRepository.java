package ma.emsi.tbiblmakina.supplier;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupplierRepository extends JpaRepository<Supplier, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    @Query("""
            select s from Supplier s
            where (:q is null or lower(s.name) like lower(concat('%', cast(:q as string), '%')))
            """)
    Page<Supplier> search(@Param("q") String q, Pageable pageable);
}
