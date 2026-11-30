package ma.emsi.tbiblmakina.user;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import ma.emsi.tbiblmakina.security.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    List<Role> findByCodeIn(Collection<RoleCode> codes);
}
