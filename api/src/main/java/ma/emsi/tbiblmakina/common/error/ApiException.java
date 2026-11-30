package ma.emsi.tbiblmakina.common.error;

import java.util.Map;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Exception métier traduite en réponse RFC 9457 par {@link GlobalExceptionHandler}.
 * {@code code} est stable et sert de clé de traduction côté interface.
 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final transient Map<String, Object> properties;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, Map.of());
    }

    public ApiException(HttpStatus status, String code, String message, Map<String, Object> properties) {
        super(message);
        this.status = status;
        this.code = code;
        this.properties = properties;
    }

    public static ApiException notFound(String resource, Object id) {
        return new ApiException(HttpStatus.NOT_FOUND, ErrorCodes.RESOURCE_NOT_FOUND,
                resource + " not found: " + id, Map.of("resource", resource));
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    /** Verrouillage optimiste : la version envoyée par le client n'est plus la version courante. */
    public static void checkVersion(Long expected, Long actual) {
        if (expected != null && !expected.equals(actual)) {
            throw new ApiException(HttpStatus.CONFLICT, ErrorCodes.CONCURRENT_MODIFICATION,
                    "The resource was modified by someone else", Map.of("currentVersion", actual));
        }
    }
}
