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

    Optional<User> findByEmployeeNumberIgnoreCase(String employeeNumber);

    boolean existsByEmployeeNumberIgnoreCaseAndIdNot(String employeeNumber, UUID id);

    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);

    /** Utilisateurs actifs d'un rôle (destinataires des notifications, techniciens du planning). */
    @Query("select distinct u from User u join u.roles r where r.code = :role and u.active = true")
    java.util.List<User> findActiveWithRole(@Param("role") RoleCode role);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsBySiteId(UUID siteId);

    @Query("select count(u) from User u join u.roles r where r.code = :role and u.active = true")
    long countActiveWithRole(@Param("role") RoleCode role);
}
