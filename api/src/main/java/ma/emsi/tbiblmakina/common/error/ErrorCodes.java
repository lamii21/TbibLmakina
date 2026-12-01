package ma.emsi.tbiblmakina.common.error;

/** Codes d'erreur stables renvoyés dans le champ {@code code} des réponses d'erreur. */
public final class ErrorCodes {

    // Génériques
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String INVALID_SORT_PROPERTY = "INVALID_SORT_PROPERTY";
    public static final String CONCURRENT_MODIFICATION = "CONCURRENT_MODIFICATION";
    public static final String DATA_INTEGRITY_VIOLATION = "DATA_INTEGRITY_VIOLATION";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    // Sécurité
    public static final String AUTHENTICATION_REQUIRED = "AUTHENTICATION_REQUIRED";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
    public static final String ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
    public static final String REFRESH_TOKEN_MISSING = "REFRESH_TOKEN_MISSING";
    public static final String REFRESH_TOKEN_INVALID = "REFRESH_TOKEN_INVALID";
    public static final String REFRESH_TOKEN_EXPIRED = "REFRESH_TOKEN_EXPIRED";
    public static final String REFRESH_TOKEN_REUSED = "REFRESH_TOKEN_REUSED";

    // Administration
    public static final String EMAIL_ALREADY_USED = "EMAIL_ALREADY_USED";
    public static final String CODE_ALREADY_USED = "CODE_ALREADY_USED";
    public static final String SELF_LOCKOUT = "SELF_LOCKOUT";
    public static final String LAST_ADMIN = "LAST_ADMIN";
    public static final String RESOURCE_IN_USE = "RESOURCE_IN_USE";
    public static final String INVALID_HIERARCHY = "INVALID_HIERARCHY";

    // Équipements, compteurs et fichiers (phase 2)
    public static final String METER_READING_DECREASING = "METER_READING_DECREASING";
    public static final String METER_READING_IN_FUTURE = "METER_READING_IN_FUTURE";
    public static final String FILE_TYPE_NOT_ALLOWED = "FILE_TYPE_NOT_ALLOWED";
    public static final String FILE_TOO_LARGE = "FILE_TOO_LARGE";
    public static final String CSV_INVALID = "CSV_INVALID";
    public static final String STORAGE_UNAVAILABLE = "STORAGE_UNAVAILABLE";

    private ErrorCodes() {
    }
}
