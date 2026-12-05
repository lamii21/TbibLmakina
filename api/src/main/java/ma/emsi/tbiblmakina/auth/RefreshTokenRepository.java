package ma.emsi.tbiblmakina.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @EntityGraph(attributePaths = "user")
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("""
            update RefreshToken t set t.revokedAt = :now, t.revokedReason = :reason
            where t.familyId = :familyId and t.revokedAt is null
            """)
    int revokeFamily(@Param("familyId") UUID familyId, @Param("now") Instant now,
            @Param("reason") RefreshToken.RevokedReason reason);

    @Modifying(flushAutomatically = true)
    @Query("""
            update RefreshToken t set t.revokedAt = :now, t.revokedReason = :reason
            where t.user.id = :userId and t.revokedAt is null
            """)
    int revokeAllForUser(@Param("userId") UUID userId, @Param("now") Instant now,
            @Param("reason") RefreshToken.RevokedReason reason);

    @Modifying(flushAutomatically = true)
    @Query("""
            update RefreshToken t set t.revokedAt = :now, t.revokedReason = :reason
            where t.user.id = :userId and t.authMethod = :method and t.revokedAt is null
            """)
    int revokeAllForUserAndMethod(@Param("userId") UUID userId,
            @Param("method") ma.emsi.tbiblmakina.security.AuthMethod method, @Param("now") Instant now,
            @Param("reason") RefreshToken.RevokedReason reason);

    @Query("select count(t) from RefreshToken t where t.user.id = :userId and t.revokedAt is null and t.expiresAt > :now")
    long countActiveForUser(@Param("userId") UUID userId, @Param("now") Instant now);
}
