package ma.emsi.tbiblmakina.health;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseHealthChecker {

    private final JdbcTemplate jdbcTemplate;

    /** Renvoie true si la base répond à une requête triviale. */
    public boolean isUp() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return Integer.valueOf(1).equals(result);
        } catch (Exception e) {
            log.warn("Base de données injoignable : {}", e.getMessage());
            return false;
        }
    }
}
