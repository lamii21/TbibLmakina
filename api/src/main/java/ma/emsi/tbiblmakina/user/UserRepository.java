package ma.emsi.tbiblmakina.user;

import java.util.Optional;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsBySiteId(UUID siteId);

    @Query("select count(u) from User u join u.roles r where r.code = :role and u.active = true")
    long countActiveWithRole(@Param("role") RoleCode role);
}
